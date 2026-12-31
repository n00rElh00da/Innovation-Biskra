import type { Role } from "@/types";
import { ApiError, apiRequest, clearCsrfToken, isApiMode } from "./api";

export type User = { id: string; name: string; role: Role; email: string };
export type Profile = Record<string, string>;
type ApiUser = { id: string; name: string; role: "USER" | "ADMIN"; email: string };
type ApiProfile = Profile & { id: string; email: string };

const demoUsers: (User & { password: string })[] = [
  { id: "u1", name: "Demo Inventor", role: "user", email: "inventor@demo.dz", password: "demo1234" },
  { id: "a1", name: "Demo Admin", role: "admin", email: "admin@demo.dz", password: "demo1234" },
];

function userFromApi(user: ApiUser): User {
  return { ...user, role: user.role === "ADMIN" ? "admin" : "user" };
}

function currentDemo(): User | null {
  if (typeof window === "undefined") return null;
  const id = localStorage.getItem("hub.session");
  const user = [...demoUsers, ...JSON.parse(localStorage.getItem("hub.accounts") || "[]")].find((x: User) => x.id === id);
  if (!user) return null;
  return { id: user.id, name: user.name, email: user.email, role: user.role === "admin" ? "admin" : "user" };
}

export const auth = {
  login: async (email: string, password: string): Promise<User> => {
    if (isApiMode) {
      const user = await apiRequest<ApiUser>("/auth/login", {
        method: "POST",
        body: JSON.stringify({ email, password }),
      });
      clearCsrfToken();
      return userFromApi(user);
    }
    const all = [...demoUsers, ...JSON.parse(localStorage.getItem("hub.accounts") || "[]")];
    const user = all.find((x: User & { password: string }) => x.email === email && x.password === password);
    if (!user) throw new Error("Invalid email or password.");
    localStorage.setItem("hub.session", user.id);
    return { id: user.id, name: user.name, email: user.email, role: user.role === "admin" ? "admin" : "user" };
  },
  register: async (f: Profile & { confirm?: string }): Promise<User> => {
    if (f.password !== f.confirm) throw new Error("Passwords do not match.");
    if (isApiMode) {
      await apiRequest<ApiUser>("/auth/register", {
        method: "POST",
        body: JSON.stringify({
          firstName: f.firstName,
          lastName: f.lastName,
          email: f.email,
          password: f.password,
          phone: f.phone || undefined,
          status: f.status || undefined,
          level: f.level || undefined,
          faculty: f.faculty || undefined,
          department: f.department || undefined,
          speciality: f.speciality || undefined,
          laboratory: f.laboratory || undefined,
        }),
      });
      return auth.login(f.email, f.password);
    }
    const all = JSON.parse(localStorage.getItem("hub.accounts") || "[]");
    if ([...demoUsers, ...all].some((x: User) => x.email === f.email)) throw new Error("Email already registered.");
    const id = crypto.randomUUID();
    localStorage.setItem("hub.accounts", JSON.stringify([...all, { id, name: `${f.firstName} ${f.lastName}`, role: "user", email: f.email, password: f.password }]));
    localStorage.setItem("hub.session", id);
    return { id, name: `${f.firstName} ${f.lastName}`, role: "user", email: f.email };
  },
  logout: async (): Promise<void> => {
    if (isApiMode) {
      try {
        await apiRequest<void>("/auth/logout", { method: "POST" });
      } finally {
        clearCsrfToken();
      }
    } else {
      localStorage.removeItem("hub.session");
    }
  },
  current: async (): Promise<User | null> => {
    if (isApiMode) {
      try {
        return userFromApi(await apiRequest<ApiUser>("/auth/me"));
      } catch (error) {
        if (error instanceof ApiError && error.status === 401) return null;
        throw error;
      }
    }
    return currentDemo();
  },
  profile: async (_id: string): Promise<Profile> => {
    if (isApiMode) {
      const profile = await apiRequest<ApiProfile>("/profile");
      const { id: _profileId, email: _email, ...fields } = profile;
      return fields;
    }
    const user = currentDemo();
    return user ? JSON.parse(localStorage.getItem(`hub.profile.${user.id}`) || "{}") : {};
  },
  saveProfile: async (_id: string, profile: Profile): Promise<void> => {
    if (isApiMode) {
      const updates = Object.fromEntries(Object.entries(profile).filter(([key]) => key !== "email"));
      await apiRequest<unknown>("/profile", { method: "PUT", body: JSON.stringify(updates) });
    } else {
      localStorage.setItem(`hub.profile.${_id}`, JSON.stringify(profile));
    }
  },
};
