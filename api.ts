const BASE = '/api';
let accessToken = localStorage.getItem('access') ?? '';
let refreshToken = localStorage.getItem('refresh') ?? '';

export const getAccessToken = () => accessToken;

function save(t: { accessToken: string; refreshToken: string }) {
    accessToken = t.accessToken;
    refreshToken = t.refreshToken;
    localStorage.setItem('access', accessToken);
    localStorage.setItem('refresh', refreshToken);
}

let refreshing: Promise<boolean> | null = null;
export function refresh(): Promise<boolean> {
    refreshing ??= fetch(`${BASE}/auth/refresh`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ refreshToken }),
    })
        .then(async (r) => { if (!r.ok) return false; save(await r.json()); return true; })
        .finally(() => { refreshing = null; });
    return refreshing;
}

export async function api<T>(path: string, init: RequestInit = {}): Promise<T> {
    const call = () => fetch(BASE + path, {
        ...init,
        headers: {
            'Content-Type': 'application/json',
            ...(accessToken ? { Authorization: `Bearer ${accessToken}` } : {}),
            ...init.headers,
        },
    });
    let res = await call();
    if (res.status === 401 && refreshToken && (await refresh())) res = await call();
    if (!res.ok) {
        const err = await res.json().catch(() => ({}));
        throw new Error(err.message ?? res.statusText);
    }
    return res.status === 204 ? (undefined as T) : res.json();
}

export const login = (username: string, password: string) =>
    fetch(`${BASE}/auth/login`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username, password }),
    }).then(async (r) => {
        if (!r.ok) throw new Error((await r.json()).message);
        save(await r.json());
    });