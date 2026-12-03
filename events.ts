import { fetchEventSource } from '@microsoft/fetch-event-source';
import { getAccessToken, refresh } from './api';

export function subscribeProject(
    projectId: number,
    onEvent: (type: string, e: { projectId: number; type: string; entityId: number }) => void,
) {
    const ctrl = new AbortController();
    const connect = async () => {
        await fetchEventSource(`/api/projects/${projectId}/events`, {
            signal: ctrl.signal,
            headers: { Authorization: `Bearer ${getAccessToken()}` },
            openWhenHidden: true,
            async onopen(res) {
                if (res.status === 401) { await refresh(); throw new Error('expired'); }
            },
            onmessage(ev) {
                if (ev.event !== 'connected') onEvent(ev.event, JSON.parse(ev.data));
            },
            onerror(err) { throw err; },
        }).catch(() => {});
        if (!ctrl.signal.aborted) setTimeout(connect, 2000);
    };
    connect();
    return () => ctrl.abort();
}