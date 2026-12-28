import { useEffect } from 'react';

export default function withLogger(WrappedComponent, label) {
  return function WithLoggerComponent(props) {
    useEffect(() => {
      console.log(`[withLogger] ${label} mounted with props:`, props);
      return () => console.log(`[withLogger] ${label} unmounted`);
    }, [props]);

    return (
      <div className="card" style={{ borderLeft: '4px solid #2563eb' }}>
        <small style={{ color: '#2563eb', fontWeight: 600 }}>HOC Logged: {label}</small>
        <WrappedComponent {...props} />
      </div>
    );
  };
}
