import { getStoredToken, USE_MOCK } from './httpClient';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1';

/**
 * Kết nối SSE tới /api/v1/events/stream bằng fetch (gửi JWT qua header Authorization)
 * và tự động kết nối lại nếu bị ngắt.
 */
export function subscribeCatalogEvents(onEvent) {
  if (USE_MOCK) {
    return () => {};
  }

  let stopped = false;
  let controller = null;
  let reconnectTimer = null;

  function scheduleReconnect() {
    if (stopped) return;
    clearTimeout(reconnectTimer);
    reconnectTimer = setTimeout(connect, 3000);
  }

  async function connect() {
    if (stopped) return;
    const token = getStoredToken();
    if (!token) return;

    controller = new AbortController();
    try {
      const response = await fetch(`${API_BASE_URL}/events/stream`, {
        method: 'GET',
        headers: {
          Authorization: `Bearer ${token}`,
          Accept: 'text/event-stream'
        },
        signal: controller.signal
      });

      if (response.status === 401 || response.status === 403) {
        return;
      }
      if (!response.ok || !response.body) {
        scheduleReconnect();
        return;
      }

      const reader = response.body.getReader();
      const decoder = new TextDecoder('utf-8');
      let buffer = '';

      while (!stopped) {
        const { value, done } = await reader.read();
        if (done) break;

        buffer += decoder.decode(value, { stream: true }).replace(/\r\n/g, '\n');

        let sepIndex;
        while ((sepIndex = buffer.indexOf('\n\n')) !== -1) {
          const rawEvent = buffer.slice(0, sepIndex);
          buffer = buffer.slice(sepIndex + 2);

          let eventName = 'message';
          const dataLines = [];
          for (const line of rawEvent.split('\n')) {
            if (line.startsWith('event:')) {
              eventName = line.slice(6).trim();
            } else if (line.startsWith('data:')) {
              dataLines.push(line.slice(5).trim());
            }
          }

          if (eventName === 'catalog-update' && dataLines.length > 0) {
            try {
              const parsed = JSON.parse(dataLines.join('\n'));
              onEvent?.(parsed);
            } catch {
              // Bỏ qua frame không hợp lệ
            }
          }
        }
      }

      if (!stopped) {
        scheduleReconnect();
      }
    } catch (err) {
      if (!stopped && err?.name !== 'AbortError') {
        scheduleReconnect();
      }
    }
  }

  connect();

  return () => {
    stopped = true;
    clearTimeout(reconnectTimer);
    if (controller) {
      controller.abort();
    }
  };
}
