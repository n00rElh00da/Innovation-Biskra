import type { Role } from "@/types";
export interface User { id: string; name: string; role: Role }
export type Profile = Record<string, string>;
const json = <T,>(k: string, d: T): T => JSON.parse(localStorage.getItem(k) ?? "null") ?? d;
const accounts: (User & { email: string; password: string })[] = [
  { id: "u1", name: "Demo Inventor", role: "inventor", email: "inventor@demo.dz", password: "demo1234" },
  { id: "admin1", name: "Demo Admin", role: "admin", email: "admin@demo.dz", password: "demo1234" },
];
export const auth = {
  login(email: string, password: string): User {
    const a = [...accounts, ...json<typeof accounts>("hub.accounts", [])].find(x => x.email === email && x.password === password);
    if (!a) throw new Error("Wrong email or password.");
    const user: User = { id: a.id, name: a.name, role: a.role };
    localStorage.setItem("hub.user", JSON.stringify(user));
    return user;
  },
  current: (): User | null => JSON.parse(localStorage.getItem("hub.user") ?? "null"),
  register(f: Profile): User {
    if (f.password !== f.confirm) throw new Error("Passwords do not match.");
    const all = json<typeof accounts>("hub.accounts", []);
    if ([...accounts, ...all].some(a => a.email === f.email)) throw new Error("This email is already registered.");
    const id = `r-${Date.now()}`;
    localStorage.setItem("hub.accounts", JSON.stringify([...all, { id, name: `${f.firstName} ${f.lastName}`, role: "inventor", email: f.email, password: f.password }]));
    const { password, confirm, ...profile } = f;
    localStorage.setItem(`hub.profile.${id}`, JSON.stringify(profile));
    return auth.login(f.email, password);
  },
  profile: (id: string) => json<Profile>(`hub.profile.${id}`, {}),
  saveProfile: (id: string, p: Profile) => localStorage.setItem(`hub.profile.${id}`, JSON.stringify(p)),
  logout: () => localStorage.removeItem("hub.user"),
};
