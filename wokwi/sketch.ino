#include <WiFi.h>
#include <PubSubClient.h>
#include <time.h>
#include <math.h>

const long DECALAGE_GMT_S = 3600;   // décalage horaire en secondes (voir la remarque plus bas)

// Mode démo : rejoue une journée entière (6h -> 20h) en 14 minutes.
// Pratique si la soutenance a lieu le soir, quand l'irradiance réelle serait 0.
const bool MODE_DEMO = false;

// ---- Réglages MQTT ----
const char* BROKER      = "broker.hivemq.com";   // broker public et gratuit
const int   BROKER_PORT = 1883;                  // port MQTT standard, non chiffré
// Le topic doit être UNIQUE (broker public) et IDENTIQUE à celui de l'application
const char* TOPIC       = "ensat/FYO/station";

WiFiClient wifiClient;            // la connexion réseau "brute"
PubSubClient mqtt(wifiClient);    // le client MQTT, qui passe par cette connexion

unsigned long dernierEnvoi = 0;   // moment du dernier envoi, en millisecondes
const unsigned long PERIODE_MS = 10000;   // on envoie toutes les 10 s

// ---- Réglages WiFi ----
// Wokwi fournit un réseau virtuel ouvert appelé "Wokwi-GUEST", sans mot de passe
const char* WIFI_SSID = "Wokwi-GUEST";
const char* WIFI_PASS = "";
float directionVent = 270.0;   // départ : vent d'ouest (océan Atlantique)

// Bruit gaussien (méthode de Box-Muller) : transforme deux nombres aléatoires
// uniformes en un nombre qui suit une loi normale de moyenne 0 et d'écart-type sigma.
// C'est ce que le cahier des charges appelle « bruit gaussien ».
float bruitGaussien(float sigma) {
  float u1 = random(1, 10000) / 10000.0;
  float u2 = random(1, 10000) / 10000.0;
  return sigma * sqrt(-2.0 * log(u1)) * cos(2.0 * PI * u2);
}

void connecterWifi() {
  Serial.print("Connexion WiFi");
  // Le 3e paramètre (canal 6) accélère la connexion dans Wokwi
  WiFi.begin(WIFI_SSID, WIFI_PASS, 6);
  while (WiFi.status() != WL_CONNECTED) {   // on attend tant que ce n'est pas connecté
    delay(250);
    Serial.print(".");
  }
  Serial.println(" OK");
}// Renvoie l'heure sous forme décimale : 13h30 -> 13.5
float heureActuelle() {
  if (MODE_DEMO) {
    unsigned long s = (millis() / 1000) % 840;   // 840 s = 14 min, qui représentent 14 h de jour
    return 6.0 + s / 60.0;                       // 1 minute réelle = 1 heure simulée
  }
  struct tm t;
  if (!getLocalTime(&t, 1000)) return 12.0;      // si l'heure n'est pas encore reçue, on suppose midi
  return t.tm_hour + t.tm_min / 60.0 + t.tm_sec / 3600.0;
}
void setup() {
  Serial.begin(115200);
  connecterWifi();
  configTime(DECALAGE_GMT_S, 0, "pool.ntp.org");   // récupère l'heure sur Internet (NTP)
  mqtt.setServer(BROKER, BROKER_PORT);   // on indique au client où se trouve le broker
}

void connecterMqtt() {
  while (!mqtt.connected()) {
    // Chaque client doit avoir un identifiant unique : on en tire un au hasard
    String id = "wokwi-station-" + String((uint32_t)esp_random(), HEX);
    Serial.print("Connexion MQTT... ");
    if (mqtt.connect(id.c_str())) {
      Serial.println("connecté");
    } else {
      Serial.printf("échec (code %d), nouvel essai dans 3 s\n", mqtt.state());
      delay(3000);
    }
  }
}
void loop() {
  delay(10);  // Laisse le simulateur respirer entre les passages.
  if (WiFi.status() != WL_CONNECTED) connecterWifi();   // reconnexion si le WiFi tombe
  if (!mqtt.connected()) connecterMqtt();               // reconnexion si le broker tombe
  mqtt.loop();   // INDISPENSABLE : maintient la connexion en vie (keep-alive)

  // On n'utilise pas delay(10000), car ça bloquerait mqtt.loop().
  // On compare plutôt le temps écoulé avec millis().
  if (millis() - dernierEnvoi < PERIODE_MS) return;
  dernierEnvoi = millis();

   float h = heureActuelle();

  // --- Irradiance : profil journalier sinusoïdal ---
  // sin() vaut 0 à 6h, 1 à 13h (midi solaire) et 0 à 20h, d'où un pic à ~1000 W/m².
  float irr = 0;
  if (h > 6.0 && h < 20.0) irr = 1000.0 * sin(PI * (h - 6.0) / 14.0);
  irr = irr * (1.0 + bruitGaussien(0.03));   // ±3 % pour simuler les nuages
  irr = constrain(irr, 0, 1200);             // reste dans les limites de la jauge

  // --- Température : minimum vers 6h, maximum vers 15h, plus du bruit gaussien ---
  float temp = 17.0 + 5.0 * sin(PI * (h - 9.0) / 12.0) + bruitGaussien(0.3);

  // --- Humidité : évolue à l'inverse de la température ---
  float hum = constrain(68.0 - 12.0 * sin(PI * (h - 9.0) / 12.0) + bruitGaussien(1.5), 20, 100);

  // --- Vent ---
  float vitesseVent = max(0.0f, 5.0f + bruitGaussien(1.2));   // une vitesse ne peut pas être négative
  // Marche aléatoire : la direction varie un peu à chaque mesure, sans sauter n'importe où
  directionVent = fmod(directionVent + bruitGaussien(8) + 360.0, 360.0);

  // --- Pression ---
  float pression = 1015.0 + bruitGaussien(0.4);

  // --- Construction du JSON ---
  // Les noms des champs doivent être EXACTEMENT ceux attendus par l'application
  char message[160];
  snprintf(message, sizeof(message),
           "{\"temp\":%.1f,\"hum\":%.1f,\"irr\":%.1f,\"windSpeed\":%.1f,\"windDir\":%d,\"pressure\":%.1f}",
           temp, hum, irr, vitesseVent, (int)directionVent, pression);

  bool ok = mqtt.publish(TOPIC, message);
  Serial.printf("[%s] %s\n", ok ? "envoyé" : "ÉCHEC", message);
}