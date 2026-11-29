/** Persist display metadata only; the HttpOnly backend session is authoritative. */
import { create } from 'zustand';
import { persist } from 'zustand/middleware';
export const useAuth = create(persist(set => ({
  user: null,
  expiresAt: null,
  login: user => set({ user, expiresAt: null }),
  logout: () => set({ user: null, expiresAt: null })
}), { name: 'cleancity-auth' }));
