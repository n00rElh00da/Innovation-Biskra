"use client";
import { Canvas, useFrame } from "@react-three/fiber";
import { useEffect, useRef, useState } from "react";
import type { Group, Mesh } from "three";
const pts = Array.from({ length: 46 }, (_, i) => { const y = 1 - (i / 45) * 2, r = Math.sqrt(1 - y * y), a = i * 2.39996; return [Math.cos(a) * r * 2, y * 2, Math.sin(a) * r * 2] as const; });
const lines = new Float32Array(pts.flatMap((p, i) => [3, 5, 8].flatMap(k => (i >= k ? [...p, ...pts[i - k]] : []))));
function Nodes({ still }: { still: boolean }) {
  const g = useRef<Group>(null), dots = useRef<(Mesh | null)[]>([]), t = useRef(still ? 9 : 0);
  useFrame((s, d) => {
    if (!g.current || still) return;
    t.current += d;
    g.current.scale.setScalar(1 - Math.pow(1 - Math.min(t.current / 1.8, 1), 3));
    g.current.rotation.y += d * 0.12;
    g.current.rotation.x += (-s.pointer.y * 0.35 - g.current.rotation.x) * 0.04;
    g.current.position.x += (s.pointer.x * 0.3 - g.current.position.x) * 0.04;
    dots.current.forEach((m, i) => m?.scale.setScalar(1 + Math.sin(t.current * 1.6 + i) * 0.22));
  });
  return <group ref={g}>
    <lineSegments><bufferGeometry><bufferAttribute attach="attributes-position" args={[lines, 3]} /></bufferGeometry><lineBasicMaterial color="#2dd4bf" transparent opacity={0.22} /></lineSegments>
    {pts.map((p, i) => <mesh key={i} position={[...p]} ref={m => { dots.current[i] = m; }}><sphereGeometry args={[i % 9 ? 0.055 : 0.13, 14, 14]} /><meshBasicMaterial color={i % 9 ? "#5eead4" : "#fbbf24"} /></mesh>)}
  </group>;
}
export default function Network() {
  const [mode, setMode] = useState<"off" | "still" | "live">("off");
  useEffect(() => { if (document.createElement("canvas").getContext("webgl2")) setMode(matchMedia("(prefers-reduced-motion: reduce)").matches ? "still" : "live"); }, []);
  return <div aria-hidden className="h-64 md:h-80">{mode !== "off" && <Canvas dpr={[1, 1.5]} camera={{ position: [0, 0, 5.8] }} frameloop={mode === "still" ? "demand" : "always"}><Nodes still={mode === "still"} /></Canvas>}</div>;
}
