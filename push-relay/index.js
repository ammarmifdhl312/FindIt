// Find-It push relay
// App simpan notifikasi dalam node "notifications". Skrip ni baca yang belum
// dihantar (sent = false) dan hantar ke phone penerima melalui FCM.
// Biar terminal ni terbuka sepanjang demo.

const fs = require("fs");
const path = require("path");
const { initializeApp, cert } = require("firebase-admin/app");
const { getDatabase } = require("firebase-admin/database");
const { getMessaging } = require("firebase-admin/messaging");

const DAY = 24 * 60 * 60 * 1000;

function readJson(file, help) {
  if (!fs.existsSync(file)) {
    console.error(`Fail tak jumpa: ${file}\n${help}`);
    process.exit(1);
  }
  return JSON.parse(fs.readFileSync(file, "utf8"));
}

async function handle(snapshot, db, messaging) {
  const n = snapshot.val();
  try {
    if (Date.now() - n.createdAt < DAY) {
      const tokenRef = db.ref(`users/${n.toUserId}/fcmToken`);
      const token = (await tokenRef.get()).val();
      if (!token) {
        console.log(`Tiada token (user dah logout?): ${n.title}`);
      } else {
        try {
          await messaging.send({
            token,
            data: { title: n.title || "Find-It", body: n.body || "", itemId: n.itemId || "" },
            android: { priority: "high" },
          });
          console.log(`Dihantar: ${n.title} - ${n.body}`);
        } catch (error) {
          if (error.code !== "messaging/registration-token-not-registered") throw error;
          await tokenRef.remove();
          console.log("Token lama dibuang. User perlu buka app semula.");
        }
      }
    }
    // Penerima mungkin dah padam notifikasi ni, jadi jangan cipta semula
    await snapshot.ref.transaction((current) => (current ? { ...current, sent: true } : current));
  } catch (error) {
    console.error(`Gagal hantar "${n.title}": ${error.message}`);
  }
}

function start() {
  const serviceAccount = readJson(
    path.join(__dirname, "serviceAccountKey.json"),
    "Firebase console > Project settings > Service accounts > Generate new private key.");
  const google = readJson(
    path.join(__dirname, "..", "app", "google-services.json"),
    "Letak google-services.json dalam folder app dulu.");
  const databaseURL = google.project_info.firebase_url;
  if (!databaseURL) {
    console.error("google-services.json tiada firebase_url. Buat Realtime Database, kemudian download semula fail tu.");
    process.exit(1);
  }

  initializeApp({ credential: cert(serviceAccount), databaseURL });
  const db = getDatabase();
  const messaging = getMessaging();
  db.ref("notifications").orderByChild("sent").equalTo(false)
    .on("child_added", (s) => handle(s, db, messaging), (e) => console.error("Database error:", e.message));
  console.log("Push relay sedang berjalan. Tekan Ctrl+C untuk berhenti.");
}

if (require.main === module) start();
module.exports = { handle };
