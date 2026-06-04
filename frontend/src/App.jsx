import { BrowserRouter, Routes, Route } from 'react-router-dom';
import Navbar from './components/Navbar';
import Dashboard from './pages/Dashboard';
import Clients from './pages/Clients';
import Rules from './pages/Rules';
import RateLimitTest from './pages/RateLimitTest';

export default function App() {
  return (
    <BrowserRouter>
      <Navbar />
      <main className="main-content">
        <Routes>
          <Route path="/" element={<Dashboard />} />
          <Route path="/clients" element={<Clients />} />
          <Route path="/rules" element={<Rules />} />
          <Route path="/test" element={<RateLimitTest />} />
        </Routes>
      </main>
    </BrowserRouter>
  );
}