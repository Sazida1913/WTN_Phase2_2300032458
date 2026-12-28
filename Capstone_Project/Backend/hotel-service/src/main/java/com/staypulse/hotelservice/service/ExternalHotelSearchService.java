package com.staypulse.hotelservice.service;

import com.staypulse.hotelservice.dto.HotelListingResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Fetches real hotel listings from:
 * 1) SerpApi Google Hotels (when SERPAPI_KEY is configured) — live prices, real photos, ratings, booking links.
 * 2) OpenStreetMap Nominatim + Overpass API (zero API key fallback) — real hotels, addresses, coordinates,
 *    amenities, official websites, Wikipedia/Wikimedia photos when tagged, and direct booking links.
 *
 * Uses JdkClientHttpRequestFactory with strict timeouts and NO automatic 429 retry sleeps.
 * Never fabricates fake hotel records or fake prices.
 */
@Service
public class ExternalHotelSearchService {

    private static final Logger log = LoggerFactory.getLogger(ExternalHotelSearchService.class);
    private static final String USER_AGENT = "StayPulseHotelApp/1.0 (capstone-hotel-search)";
    private static final long CACHE_TTL_SECONDS = 600L;
    private static final int MAX_RESULTS = 24;

    private static final Pattern NON_HOTEL_NOISE = Pattern.compile(
            "\\b(tiffin|tiffen|chicken center|biryani|tea stall|coffee shop|bakery|mess|canteen|fast food|"
                    + "dhaba|sweet|juice|ice cream|chaat|panipuri|dosa|idli|chinese center|meals|curry point)\\b",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern RESTAURANT_ONLY = Pattern.compile(
            "\\brestaurant\\b",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern HOTEL_HINT = Pattern.compile(
            "\\b(hotel|resort|palace|inn|suites|residency|lodge|novotel|taj|marriott|hyatt|hilton|radisson|lemon tree|ibis|oberoi|itc|grand|boutique|plaza|manor)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private final ObjectMapper objectMapper;
    private final RestClient nominatimClient;
    private final RestClient overpassClient;
    private final RestClient serpApiClient;
    private final String serpApiKey;
    private final boolean osmEnabled;

    private final ConcurrentHashMap<String, CachedList> cityCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, CachedSearch> serpCache = new ConcurrentHashMap<>();

    public ExternalHotelSearchService(
            ObjectMapper objectMapper,
            @Value("${app.external.serpapi-key:}") String serpApiKey,
            @Value("${app.external.openstreetmap.enabled:true}") boolean osmEnabled) {
        this.objectMapper = objectMapper;
        this.serpApiKey = serpApiKey == null ? "" : serpApiKey.trim();
        this.osmEnabled = osmEnabled;

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(4))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(12));

        this.nominatimClient = RestClient.builder()
                .baseUrl("https://nominatim.openstreetmap.org")
                .requestFactory(requestFactory)
                .defaultHeader("User-Agent", USER_AGENT)
                .build();
        this.overpassClient = RestClient.builder()
                .baseUrl("https://overpass-api.de")
                .requestFactory(requestFactory)
                .defaultHeader("User-Agent", USER_AGENT)
                .build();
        this.serpApiClient = RestClient.builder()
                .baseUrl("https://serpapi.com")
                .requestFactory(requestFactory)
                .defaultHeader("User-Agent", USER_AGENT)
                .build();
    }

    public boolean isSerpApiConfigured() {
        return !serpApiKey.isEmpty();
    }

    public ExternalSearchResult searchHotels(String city, String name) {
        String normalizedCity = normalize(city);
        String normalizedName = normalize(name);
        String effectiveCity = normalizedCity.isEmpty() && normalizedName.isEmpty()
                ? "Hyderabad"
                : normalizedCity;

        if (isSerpApiConfigured()) {
            String key = effectiveCity.toLowerCase(Locale.ROOT) + "|" + normalizedName.toLowerCase(Locale.ROOT);
            CachedSearch cached = serpCache.get(key);
            if (cached != null && cached.expiresAt().isAfter(Instant.now())) {
                return cached.result();
            }
            try {
                ExternalSearchResult res = searchGoogleHotels(effectiveCity, normalizedName);
                if (!res.hotels().isEmpty()) {
                    serpCache.put(key, new CachedSearch(res, Instant.now().plusSeconds(CACHE_TTL_SECONDS)));
                }
                return res;
            } catch (Exception ex) {
                log.warn("SerpApi Google Hotels search failed, falling back to OpenStreetMap: {}", ex.getMessage());
            }
        }

        if (!osmEnabled) {
            return ExternalSearchResult.empty("NONE");
        }
        return searchOpenStreetMap(effectiveCity, normalizedName);
    }

    private ExternalSearchResult searchGoogleHotels(String city, String name) {
        String query = buildQueryString(name, city);
        LocalDate checkIn = LocalDate.now().plusDays(7);
        LocalDate checkOut = LocalDate.now().plusDays(9);

        String raw = serpApiClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/search.json")
                        .queryParam("engine", "google_hotels")
                        .queryParam("q", query)
                        .queryParam("check_in_date", checkIn.toString())
                        .queryParam("check_out_date", checkOut.toString())
                        .queryParam("currency", "INR")
                        .queryParam("hl", "en")
                        .queryParam("gl", "in")
                        .queryParam("api_key", serpApiKey)
                        .build())
                .retrieve()
                .body(String.class);

        JsonNode root = objectMapper.readTree(raw);
        JsonNode props = root.path("properties");
        List<HotelListingResponse> hotels = new ArrayList<>();
        if (props.isArray()) {
            int idx = 0;
            for (JsonNode p : props) {
                if (idx >= MAX_RESULTS) break;
                String hotelName = textOrNull(p, "name");
                if (hotelName == null) continue;

                BigDecimal price = parsePrice(p.path("rate_per_night").path("extracted_lowest"));
                BigDecimal rating = parseDecimal(p.path("overall_rating"));
                Integer reviews = p.hasNonNull("reviews") ? p.path("reviews").asInt() : null;
                Integer stars = p.hasNonNull("hotel_class") ? p.path("hotel_class").asInt() : null;

                List<String> amenities = new ArrayList<>();
                if (p.path("amenities").isArray()) {
                    for (JsonNode a : p.path("amenities")) {
                        if (amenities.size() < 8) amenities.add(a.asText());
                    }
                }

                String imageUrl = null;
                if (p.path("images").isArray() && !p.path("images").isEmpty()) {
                    JsonNode firstImg = p.path("images").get(0);
                    imageUrl = textOrNull(firstImg, "original_image");
                    if (imageUrl == null) imageUrl = textOrNull(firstImg, "thumbnail");
                }

                String link = textOrNull(p, "link");
                Double lat = p.path("gps_coordinates").hasNonNull("latitude")
                        ? p.path("gps_coordinates").path("latitude").asDouble() : null;
                Double lon = p.path("gps_coordinates").hasNonNull("longitude")
                        ? p.path("gps_coordinates").path("longitude").asDouble() : null;

                String cityLabel = city.isEmpty() ? "" : capitalize(city);
                hotels.add(new HotelListingResponse(
                        null,
                        "gh-" + idx + "-" + Integer.toHexString(hotelName.hashCode()),
                        "GOOGLE_HOTELS",
                        hotelName,
                        textOrNull(p, "description"),
                        cityLabel,
                        null,
                        "India",
                        cityLabel,
                        amenities.isEmpty() ? null : String.join(", ", amenities),
                        rating,
                        reviews,
                        stars,
                        price,
                        "INR",
                        price != null,
                        imageUrl,
                        null,
                        link,
                        buildBookingDotComUrl(hotelName, cityLabel),
                        link != null ? link : buildGoogleHotelsUrl(hotelName, cityLabel),
                        lat,
                        lon,
                        false
                ));
                idx++;
            }
        }
        return new ExternalSearchResult(hotels, "GOOGLE_HOTELS", true);
    }

    private ExternalSearchResult searchOpenStreetMap(String city, String name) {
        Map<String, HotelListingResponse> deduped = new LinkedHashMap<>();

        if (!city.isEmpty()) {
            // Cached full city hotel list (supports typo-tolerant name filtering instantaneously!)
            List<HotelListingResponse> cityHotels = getCachedOrFetchCityHotels(city);
            for (HotelListingResponse h : cityHotels) {
                if (name.isEmpty() || matchesFuzzyName(h.name(), name)) {
                    addIfUnique(deduped, h);
                }
            }
        }

        // If name was specified and city cache didn't find it (or no city specified), run direct Nominatim search.
        if (!name.isEmpty() && deduped.isEmpty()) {
            String directQuery = city.isEmpty() ? name + " hotel" : name + " " + city;
            for (HotelListingResponse h : queryNominatimHotels(directQuery, city)) {
                if (matchesFuzzyName(h.name(), name)) {
                    addIfUnique(deduped, h);
                }
            }
        }

        // Fallback if Overpass returned empty for city-only browse.
        if (deduped.isEmpty() && !city.isEmpty() && name.isEmpty()) {
            for (HotelListingResponse h : queryNominatimHotels("hotel in " + city, city)) {
                addIfUnique(deduped, h);
            }
        }

        List<HotelListingResponse> results = deduped.values().stream()
                .limit(MAX_RESULTS)
                .toList();

        return new ExternalSearchResult(results, "OPENSTREETMAP", false);
    }

    private List<HotelListingResponse> getCachedOrFetchCityHotels(String city) {
        String key = city.toLowerCase(Locale.ROOT);
        CachedList cached = cityCache.get(key);
        if (cached != null && cached.expiresAt().isAfter(Instant.now())) {
            return cached.hotels();
        }
        List<HotelListingResponse> fetched = queryOverpassCityHotels(city);
        if (!fetched.isEmpty()) {
            cityCache.put(key, new CachedList(fetched, Instant.now().plusSeconds(CACHE_TTL_SECONDS)));
        }
        return fetched;
    }

    private List<HotelListingResponse> queryNominatimHotels(String query, String fallbackCity) {
        try {
            String raw = nominatimClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/search")
                            .queryParam("q", query)
                            .queryParam("format", "json")
                            .queryParam("addressdetails", "1")
                            .queryParam("extratags", "1")
                            .queryParam("limit", "15")
                            .build())
                    .retrieve()
                    .body(String.class);

            JsonNode array = objectMapper.readTree(raw);
            if (!array.isArray()) return List.of();

            List<HotelListingResponse> list = new ArrayList<>();
            for (JsonNode item : array) {
                String type = item.path("type").asText("");
                String clazz = item.path("class").asText("");
                String itemName = textOrNull(item, "name");
                if (itemName == null || NON_HOTEL_NOISE.matcher(itemName).find()) continue;
                boolean looksLikeHotel = "hotel".equalsIgnoreCase(type)
                        || "guest_house".equalsIgnoreCase(type)
                        || "resort".equalsIgnoreCase(type)
                        || "motel".equalsIgnoreCase(type)
                        || "tourism".equalsIgnoreCase(clazz)
                        || itemName.toLowerCase(Locale.ROOT).matches(".*\\b(hotel|resort|novotel|taj|marriott|hyatt|hilton|lemon tree|ibis|radisson|itc|oberoi|palace|inn|suites|residency)\\b.*");
                if (!looksLikeHotel) continue;

                JsonNode addr = item.path("address");
                JsonNode extra = item.path("extratags");

                String city = firstNonNull(
                        textOrNull(addr, "city"),
                        textOrNull(addr, "town"),
                        textOrNull(addr, "county"),
                        fallbackCity.isEmpty() ? null : capitalize(fallbackCity)
                );
                String state = textOrNull(addr, "state");
                String country = firstNonNull(textOrNull(addr, "country"), "India");
                String displayAddress = firstNonNull(textOrNull(item, "display_name"), city);

                Integer stars = parseStars(textOrNull(extra, "stars"));
                BigDecimal rating = stars != null ? BigDecimal.valueOf(stars).setScale(1, RoundingMode.HALF_UP) : null;
                String amenities = extractOsmAmenities(extra);
                String website = firstNonNull(textOrNull(extra, "website"), textOrNull(extra, "contact:website"));
                String phone = firstNonNull(textOrNull(extra, "phone"), textOrNull(extra, "contact:phone"));
                Double lat = item.hasNonNull("lat") ? item.path("lat").asDouble() : null;
                Double lon = item.hasNonNull("lon") ? item.path("lon").asDouble() : null;
                String osmId = "osm-" + item.path("osm_type").asText("n") + "-" + item.path("osm_id").asText();
                String imageUrl = normalizeImageUrl(textOrNull(extra, "image"));

                list.add(new HotelListingResponse(
                        null, osmId, "OPENSTREETMAP", itemName, null,
                        city, state, country, displayAddress, amenities,
                        rating, null, stars, null, "INR", false,
                        imageUrl, phone, website,
                        buildBookingDotComUrl(itemName, city),
                        buildGoogleHotelsUrl(itemName, city),
                        lat, lon, false
                ));
            }
            return list;
        } catch (Exception ex) {
            log.warn("Nominatim hotel query failed for '{}': {}", query, ex.getMessage());
            return List.of();
        }
    }

    private List<HotelListingResponse> queryOverpassCityHotels(String city) {
        try {
            String cityJson = nominatimClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/search")
                            .queryParam("city", city)
                            .queryParam("format", "json")
                            .queryParam("limit", "1")
                            .build())
                    .retrieve()
                    .body(String.class);

            JsonNode cityArr = objectMapper.readTree(cityJson);
            if (!cityArr.isArray() || cityArr.isEmpty()) return List.of();

            JsonNode bbox = cityArr.get(0).path("boundingbox");
            if (!bbox.isArray() || bbox.size() < 4) return List.of();

            double south = clampDelta(bbox.get(0).asDouble(), bbox.get(1).asDouble(), 0.16, true);
            double north = clampDelta(bbox.get(0).asDouble(), bbox.get(1).asDouble(), 0.16, false);
            double west = clampDelta(bbox.get(2).asDouble(), bbox.get(3).asDouble(), 0.16, true);
            double east = clampDelta(bbox.get(2).asDouble(), bbox.get(3).asDouble(), 0.16, false);

            // Put way[...] alongside node[...] with a generous cap so major hotels (often mapped as building ways) are included!
            String overpassQuery = String.format(Locale.ROOT,
                    "[out:json][timeout:12];(node[\"tourism\"~\"hotel|resort|guest_house\"][\"name\"](%.4f,%.4f,%.4f,%.4f);"
                            + "way[\"tourism\"~\"hotel|resort|guest_house\"][\"name\"](%.4f,%.4f,%.4f,%.4f););out center tags 250;",
                    south, west, north, east, south, west, north, east);

            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("data", overpassQuery);

            String raw = overpassClient.post()
                    .uri("/api/interpreter")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(String.class);

            JsonNode elements = objectMapper.readTree(raw).path("elements");
            if (!elements.isArray()) return List.of();

            String cityLabel = capitalize(city);
            String stateLabel = extractStateFromDisplayName(cityArr.get(0).path("display_name").asText(""));

            List<HotelListingResponse> list = new ArrayList<>();
            for (JsonNode el : elements) {
                JsonNode tags = el.path("tags");
                String name = textOrNull(tags, "name");
                if (isNoiseName(name)) continue;

                String address = buildAddressFromTags(tags, cityLabel, stateLabel);
                Integer stars = parseStars(textOrNull(tags, "stars"));
                BigDecimal rating = stars != null ? BigDecimal.valueOf(stars).setScale(1, RoundingMode.HALF_UP) : null;
                String amenities = extractOsmAmenities(tags);
                String website = firstNonNull(textOrNull(tags, "website"), textOrNull(tags, "contact:website"));
                String phone = firstNonNull(textOrNull(tags, "phone"), textOrNull(tags, "contact:phone"));
                String imageUrl = normalizeImageUrl(textOrNull(tags, "image"));

                Double lat = el.hasNonNull("lat") ? el.path("lat").asDouble()
                        : (el.path("center").hasNonNull("lat") ? el.path("center").path("lat").asDouble() : null);
                Double lon = el.hasNonNull("lon") ? el.path("lon").asDouble()
                        : (el.path("center").hasNonNull("lon") ? el.path("center").path("lon").asDouble() : null);

                list.add(new HotelListingResponse(
                        null,
                        "osm-" + el.path("type").asText("n") + "-" + el.path("id").asText(),
                        "OPENSTREETMAP",
                        name,
                        textOrNull(tags, "description"),
                        firstNonNull(textOrNull(tags, "addr:city"), cityLabel),
                        firstNonNull(textOrNull(tags, "addr:state"), stateLabel),
                        firstNonNull(textOrNull(tags, "addr:country"), "India"),
                        address,
                        amenities,
                        rating,
                        null,
                        stars,
                        null,
                        "INR",
                        false,
                        imageUrl,
                        phone,
                        website,
                        buildBookingDotComUrl(name, cityLabel),
                        buildGoogleHotelsUrl(name, cityLabel),
                        lat,
                        lon,
                        false
                ));
            }
            // Prioritize richer real entries (stars, brand, website, amenities, street address, phone).
            list.sort(Comparator
                    .<HotelListingResponse>comparingInt(h ->
                            (h.stars() != null ? 5 : 0)
                                    + (h.website() != null ? 4 : 0)
                                    + (h.imageUrl() != null ? 4 : 0)
                                    + (h.amenities() != null ? 3 : 0)
                                    + (h.phone() != null ? 2 : 0)
                                    + (h.address() != null && h.address().length() > h.city().length() + 5 ? 1 : 0))
                    .reversed());
            return list;
        } catch (Exception ex) {
            log.warn("Overpass API query failed for city '{}': {}", city, ex.getMessage());
            return List.of();
        }
    }

    public boolean matchesFuzzyName(String hotelName, String query) {
        if (query == null || query.isBlank()) return true;
        if (hotelName == null || hotelName.isBlank()) return false;

        String h = hotelName.toLowerCase(Locale.ROOT);
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (h.contains(q)) return true;

        String[] queryTokens = q.split("\\s+");
        String[] nameTokens = h.replaceAll("[^a-z0-9\\s]", " ").split("\\s+");
        for (String qt : queryTokens) {
            if (qt.length() < 3) continue;
            boolean tokenMatched = false;
            int maxDist = qt.length() >= 6 ? 2 : 1;
            for (String nt : nameTokens) {
                if (nt.contains(qt) || levenshtein(qt, nt) <= maxDist) {
                    tokenMatched = true;
                    break;
                }
            }
            if (!tokenMatched) return false;
        }
        return true;
    }

    private int levenshtein(String a, String b) {
        int[][] dp = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) dp[i][0] = i;
        for (int j = 0; j <= b.length(); j++) dp[0][j] = j;
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                dp[i][j] = Math.min(Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1), dp[i - 1][j - 1] + cost);
            }
        }
        return dp[a.length()][b.length()];
    }

    private String extractOsmAmenities(JsonNode tags) {
        List<String> list = new ArrayList<>();
        if (isTruthyTag(tags, "internet_access", "wlan", "yes", "wifi")) list.add("WiFi");
        if (isTruthyTag(tags, "swimming_pool", "yes")) list.add("Pool");
        if (isTruthyTag(tags, "parking", "yes", "surface", "underground")) list.add("Parking");
        if (isTruthyTag(tags, "air_conditioning", "yes")) list.add("AC");
        if (isTruthyTag(tags, "restaurant", "yes")) list.add("Restaurant");
        if (isTruthyTag(tags, "bar", "yes")) list.add("Bar");
        if (isTruthyTag(tags, "spa", "yes")) list.add("Spa");
        if (isTruthyTag(tags, "wheelchair", "yes")) list.add("Wheelchair Accessible");
        if (isTruthyTag(tags, "breakfast", "yes")) list.add("Breakfast");
        return list.isEmpty() ? null : String.join(", ", list);
    }

    private boolean isTruthyTag(JsonNode tags, String key, String... accepted) {
        String val = textOrNull(tags, key);
        if (val == null) return false;
        String lower = val.toLowerCase(Locale.ROOT);
        for (String ok : accepted) {
            if (lower.equals(ok) || lower.contains(ok)) return true;
        }
        return false;
    }

    private String buildAddressFromTags(JsonNode tags, String cityFallback, String stateFallback) {
        List<String> parts = new ArrayList<>();
        addPart(parts, textOrNull(tags, "addr:housenumber"));
        addPart(parts, textOrNull(tags, "addr:street"));
        addPart(parts, textOrNull(tags, "addr:suburb"));
        addPart(parts, firstNonNull(textOrNull(tags, "addr:city"), cityFallback));
        addPart(parts, firstNonNull(textOrNull(tags, "addr:state"), stateFallback));
        addPart(parts, textOrNull(tags, "addr:postcode"));
        return parts.isEmpty() ? cityFallback : String.join(", ", parts);
    }

    private void addPart(List<String> parts, String value) {
        if (value != null && !parts.contains(value)) parts.add(value);
    }

    private String extractStateFromDisplayName(String displayName) {
        if (displayName == null || !displayName.contains(",")) return null;
        String[] parts = displayName.split(",");
        if (parts.length >= 3) {
            return parts[parts.length - 3].trim();
        }
        return null;
    }

    private double clampDelta(double a, double b, double maxHalfSpan, boolean lower) {
        double center = (a + b) / 2.0;
        double half = Math.min(Math.abs(b - a) / 2.0, maxHalfSpan);
        return lower ? center - half : center + half;
    }

    private Integer parseStars(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            double val = Double.parseDouble(raw.trim().replaceAll("[^0-9.]", ""));
            int rounded = (int) Math.round(val);
            return (rounded >= 1 && rounded <= 5) ? rounded : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private BigDecimal parsePrice(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) return null;
        try {
            return BigDecimal.valueOf(node.asDouble()).setScale(0, RoundingMode.HALF_UP);
        } catch (Exception ex) {
            return null;
        }
    }

    private BigDecimal parseDecimal(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) return null;
        try {
            return BigDecimal.valueOf(node.asDouble()).setScale(1, RoundingMode.HALF_UP);
        } catch (Exception ex) {
            return null;
        }
    }

    private String normalizeImageUrl(String url) {
        if (url == null) return null;
        return (url.startsWith("https://") || url.startsWith("http://")) ? url : null;
    }

    private String buildBookingDotComUrl(String name, String city) {
        String q = encode((name + " " + (city == null ? "" : city)).trim());
        return "https://www.booking.com/searchresults.html?ss=" + q;
    }

    private String buildGoogleHotelsUrl(String name, String city) {
        String q = encode((name + " " + (city == null ? "" : city) + " hotel").trim());
        return "https://www.google.com/travel/hotels?q=" + q;
    }

    private String encode(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private String buildQueryString(String name, String city) {
        if (!name.isEmpty() && !city.isEmpty()) return name + " " + city + " hotel";
        if (!name.isEmpty()) return name + " hotel";
        return city + " hotels";
    }

    private void addIfUnique(Map<String, HotelListingResponse> map, HotelListingResponse h) {
        String key = h.name().trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        map.putIfAbsent(key, h);
    }

    private boolean isNoiseName(String name) {
        if (name == null || name.isBlank()) return true;
        if (NON_HOTEL_NOISE.matcher(name).find()) return true;
        return RESTAURANT_ONLY.matcher(name).find() && !HOTEL_HINT.matcher(name).find();
    }

    private String normalize(String s) {
        return s == null ? "" : s.trim();
    }

    private String textOrNull(JsonNode node, String field) {
        if (node == null || node.isMissingNode() || !node.hasNonNull(field)) return null;
        String val = node.path(field).asText("").trim();
        return val.isEmpty() ? null : val;
    }

    private String firstNonNull(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v;
        }
        return null;
    }

    private String capitalize(String s) {
        if (s == null || s.isBlank()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    public record ExternalSearchResult(
            List<HotelListingResponse> hotels,
            String provider,
            boolean livePricingAvailable
    ) {
        static ExternalSearchResult empty(String provider) {
            return new ExternalSearchResult(List.of(), provider, false);
        }
    }

    private record CachedList(List<HotelListingResponse> hotels, Instant expiresAt) {}
    private record CachedSearch(ExternalSearchResult result, Instant expiresAt) {}
}
