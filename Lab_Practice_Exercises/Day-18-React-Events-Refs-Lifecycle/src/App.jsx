import React, { Component, useEffect, useRef, useState } from 'react';

class LifecycleClassDemo extends Component {
  constructor(props) {
    super(props);
    this.state = { count: 0 };
  }
  componentDidMount() {
    this.props.onLog('Class: componentDidMount()');
  }
  componentDidUpdate(prevProps, prevState) {
    if (prevState.count !== this.state.count) {
      this.props.onLog(`Class: componentDidUpdate() -> count=${this.state.count}`);
    }
  }
  componentWillUnmount() {
    this.props.onLog('Class: componentWillUnmount()');
  }
  render() {
    return (
      <div className="card">
        <h3>Class Component Lifecycle</h3>
        <p>Count: {this.state.count}</p>
        <button onClick={() => this.setState((s) => ({ count: s.count + 1 }))}>Update Class State</button>
      </div>
    );
  }
}

function LifecycleHookDemo({ onLog }) {
  const [count, setCount] = useState(0);

  useEffect(() => {
    onLog('useEffect: Mounted (equivalent to componentDidMount)');
    return () => onLog('useEffect: Cleanup (equivalent to componentWillUnmount)');
  }, []);

  useEffect(() => {
    if (count > 0) onLog(`useEffect: Updated -> count=${count} (equivalent to componentDidUpdate)`);
  }, [count]);

  return (
    <div className="card">
      <h3>Functional Component (useEffect)</h3>
      <p>Count: {count}</p>
      <button onClick={() => setCount((c) => c + 1)}>Update Hook State</button>
    </div>
  );
}

export default function App() {
  const [text, setText] = useState('');
  const [submitted, setSubmitted] = useState('');
  const [showLifecycle, setShowLifecycle] = useState(true);
  const [logs, setLogs] = useState([]);
  const inputRef = useRef(null);
  const boxRef = useRef(null);

  const addLog = (msg) => setLogs((prev) => [`[${new Date().toLocaleTimeString()}] ${msg}`, ...prev].slice(0, 12));

  const handleSubmit = (e) => {
    e.preventDefault();
    setSubmitted(inputRef.current?.value || text);
    addLog(`onSubmit fired: "${inputRef.current?.value}"`);
  };

  const highlightBox = () => {
    if (boxRef.current) {
      boxRef.current.style.background = '#fef08a';
      boxRef.current.style.borderColor = '#eab308';
    }
    inputRef.current?.focus();
    addLog('useRef focused input & styled DOM element');
  };

  return (
    <>
      <header><h1 style={{ margin: 0 }}>Day-18: Events, Refs & Lifecycle</h1></header>
      <main className="container">
        <div className="card" ref={boxRef}>
          <h2>Events (onClick, onChange, onSubmit) & useRef</h2>
          <form onSubmit={handleSubmit} style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <input
              ref={inputRef}
              value={text}
              onChange={(e) => { setText(e.target.value); addLog(`onChange: "${e.target.value}"`); }}
              placeholder="Type student name..."
            />
            <button type="submit">Submit</button>
            <button type="button" className="secondary" onClick={highlightBox}>Focus & Access DOM (useRef)</button>
          </form>
          {submitted && <p>Submitted via ref/form: <strong>{submitted}</strong></p>}
        </div>

        <button className="secondary" style={{ marginBottom: 12 }} onClick={() => setShowLifecycle((v) => !v)}>
          {showLifecycle ? 'Unmount Lifecycle Demos' : 'Mount Lifecycle Demos'}
        </button>

        {showLifecycle && (
          <div className="grid">
            <LifecycleClassDemo onLog={addLog} />
            <LifecycleHookDemo onLog={addLog} />
          </div>
        )}

        <div className="card">
          <h3>Lifecycle & Event Logs</h3>
          <ul>{logs.map((l, i) => <li key={i}><code>{l}</code></li>)}</ul>
        </div>
      </main>
    </>
  );
}
