#!/usr/bin/env node
/**
 * FamilyChat signaling server — one WebSocket, 1:1 rooms, 6-digit codes.
 * Deploy: node server.js (PORT env, default 8080)
 */

const http = require("http");
const { WebSocketServer, WebSocket } = require("ws");
const crypto = require("crypto");

const PORT = parseInt(process.env.PORT || "8080", 10);
const CODE_TTL_MS = 30 * 60 * 1000; // 30 min
const MAX_ROOMS = 10_000;

/** @type {Map<string, { code: string, peers: WebSocket[], created: number }>} */
const rooms = new Map();

/** @type {Map<WebSocket, { roomId: string, peerId: string }>} */
const clients = new Map();

function generateCode() {
  let code;
  do {
    code = String(crypto.randomInt(0, 1_000_000)).padStart(6, "0");
  } while ([...rooms.values()].some((r) => r.code === code));
  return code;
}

function formatCode(code) {
  return `${code.slice(0, 2)}-${code.slice(2, 4)}-${code.slice(4, 6)}`;
}

function normalizeCode(input) {
  return String(input || "").replace(/\D/g, "").slice(0, 6);
}

function send(ws, type, payload = {}) {
  if (ws.readyState === WebSocket.OPEN) {
    ws.send(JSON.stringify({ type, ...payload }));
  }
}

function broadcast(room, except, type, payload) {
  for (const peer of room.peers) {
    if (peer !== except && peer.readyState === WebSocket.OPEN) {
      send(peer, type, payload);
    }
  }
}

function cleanupRoom(roomId) {
  const room = rooms.get(roomId);
  if (!room) return;
  room.peers = room.peers.filter((p) => p.readyState === WebSocket.OPEN);
  if (room.peers.length === 0) {
    rooms.delete(roomId);
  }
}

function leave(ws) {
  const meta = clients.get(ws);
  if (!meta) return;
  const { roomId, peerId } = meta;
  clients.delete(ws);
  const room = rooms.get(roomId);
  if (!room) return;
  room.peers = room.peers.filter((p) => p !== ws);
  broadcast(room, ws, "peer-left", { peerId });
  cleanupRoom(roomId);
}

function pruneExpired() {
  const now = Date.now();
  for (const [roomId, room] of rooms) {
    if (room.peers.length === 0 && now - room.created > CODE_TTL_MS) {
      rooms.delete(roomId);
    }
  }
}

setInterval(pruneExpired, 60_000);

const server = http.createServer((req, res) => {
  if (req.url === "/health") {
    res.writeHead(200, { "Content-Type": "application/json" });
    res.end(JSON.stringify({ ok: true, rooms: rooms.size }));
    return;
  }
  res.writeHead(404);
  res.end();
});

const wss = new WebSocketServer({ server, path: "/ws" });

wss.on("connection", (ws) => {
  const peerId = crypto.randomUUID();

  ws.on("message", (raw) => {
    let msg;
    try {
      msg = JSON.parse(raw.toString());
    } catch {
      send(ws, "error", { message: "invalid_json" });
      return;
    }

    const { type } = msg;

    switch (type) {
      case "create": {
        if (clients.has(ws)) {
          send(ws, "error", { message: "already_in_room" });
          return;
        }
        if (rooms.size >= MAX_ROOMS) {
          send(ws, "error", { message: "server_full" });
          return;
        }
        const roomId = crypto.randomUUID();
        const code = generateCode();
        const room = { code, peers: [ws], created: Date.now() };
        rooms.set(roomId, room);
        clients.set(ws, { roomId, peerId });
        send(ws, "created", {
          roomId,
          code,
          codeFormatted: formatCode(code),
          peerId,
          deepLink: `familychat://call/${code}`,
        });
        break;
      }

      case "join": {
        if (clients.has(ws)) {
          send(ws, "error", { message: "already_in_room" });
          return;
        }
        const code = normalizeCode(msg.code);
        if (code.length !== 6) {
          send(ws, "error", { message: "invalid_code" });
          return;
        }
        let roomId = null;
        let room = null;
        for (const [id, r] of rooms) {
          if (r.code === code) {
            roomId = id;
            room = r;
            break;
          }
        }
        if (!room) {
          send(ws, "error", { message: "room_not_found" });
          return;
        }
        if (room.peers.length >= 2) {
          send(ws, "error", { message: "room_full" });
          return;
        }
        room.peers.push(ws);
        clients.set(ws, { roomId, peerId });
        send(ws, "joined", {
          roomId,
          code,
          codeFormatted: formatCode(code),
          peerId,
        });
        const host = room.peers[0];
        if (host && host !== ws) {
          send(host, "peer-joined", { peerId, video: !!msg.video });
          send(ws, "peer-present", { peerId: clients.get(host)?.peerId });
        }
        break;
      }

      case "offer":
      case "answer":
      case "ice-candidate":
      case "ringing":
      case "accept":
      case "reject":
      case "hangup":
      case "mute":
      case "video-toggle": {
        const meta = clients.get(ws);
        if (!meta) {
          send(ws, "error", { message: "not_in_room" });
          return;
        }
        const room = rooms.get(meta.roomId);
        if (!room) return;
        broadcast(room, ws, type, {
          ...msg,
          from: meta.peerId,
        });
        if (type === "hangup") {
          leave(ws);
        }
        break;
      }

      case "ping":
        send(ws, "pong");
        break;

      default:
        send(ws, "error", { message: "unknown_type" });
    }
  });

  ws.on("close", () => leave(ws));
  ws.on("error", () => leave(ws));
});

server.listen(PORT, "0.0.0.0", () => {
  console.log(`FamilyChat signaling on ws://0.0.0.0:${PORT}/ws`);
});
