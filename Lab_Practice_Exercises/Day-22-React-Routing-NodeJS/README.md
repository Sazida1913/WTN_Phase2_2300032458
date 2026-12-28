# Day-22: Routing Transitions and Node.js

## React Nested & Dynamic Routing
- Nested routes: `/students` → `/students/:id` → `/students/:id/marks` using `<Outlet />` and `useParams()`
- Run: `npm install && npm run dev`

## Node.js Demos (`node-demos/`)
- `node node-demos/server.js` — Basic Node.js `http` server (port `3001`)
- `node node-demos/student-json-server.js` — Student JSON HTTP server (port `3002`)
- `node node-demos/core-concepts.js` — Demonstrates **Buffers**, **Streams**, and **File System (`fs`)**

## Node.js Core Concepts Summary
- **Node Modules:** Reusable JS files imported/exported via ESM (`import`/`export`) or CommonJS (`require`/`module.exports`).
- **npm:** Node Package Manager for installing and versioning dependencies defined in `package.json`.
- **Buffers:** Fixed-length raw binary memory chunks for handling TCP/file binary data.
- **Streams:** Event-driven chunked data pipelines (`Readable`, `Writable`, `Duplex`, `Transform`).
- **File System (`fs`):** Built-in module for sync/async file reading, writing, and streaming.
