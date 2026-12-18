const int PIR = 2, LED = 7;

enum State { DISARMED, ARMED, ALARM };
State state = DISARMED;
char buffer[16];
byte length = 0;
unsigned long lastReport = 0, lastBlink = 0, testUntil = 0;
bool high = false;

void setup() {
  pinMode(PIR, INPUT);
  pinMode(LED, OUTPUT);
  Serial.begin(9600);
  Serial.println("READY");
}

void loop() {
  readCommands();
  if (state == ARMED && digitalRead(PIR) == HIGH) {
    state = ALARM;
    report();
  }
  if (state == ALARM) blinkLed();
  else digitalWrite(LED, millis() < testUntil);
  if (millis() - lastReport >= 1000) report();
}

void report() {
  lastReport = millis();
  Serial.print("STATE:");
  Serial.println(state == ALARM ? "ALARM" : state == ARMED ? "ARMED" : "DISARMED");
  Serial.print("MOTION:");
  Serial.println(digitalRead(PIR));
}

// Fast LED blinking for the alarm, without delay()
void blinkLed() {
  if (millis() - lastBlink >= 150) {
    lastBlink = millis();
    high = !high;
    digitalWrite(LED, high);
  }
}

void readCommands() {
  while (Serial.available() > 0) {
    char c = Serial.read();
    if (c == '\n') {
      buffer[length] = '\0';
      handle(buffer);
      length = 0;
    } else if (c != '\r' && length < sizeof(buffer) - 1) {
      buffer[length++] = c;
    }
  }
}

void handle(const char *command) {
  if (strcmp(command, "ARM") == 0) {
    if (state == DISARMED) state = ARMED;
  } else if (strcmp(command, "DISARM") == 0) {
    state = DISARMED;
    digitalWrite(LED, LOW);
  } else if (strcmp(command, "TEST") == 0) {
    testUntil = millis() + 500;
  } else {
    Serial.println("ERR UNKNOWN_COMMAND");
    return;
  }
  Serial.print("OK ");
  Serial.println(command);
  report();
}
