// Every text shown on the display, in Spanish and in English.
// Line limits: 21 characters for messages, 25 for the rows of the details.
#pragma once

#include "altitude_alert.h"

enum Language : uint8_t { SPANISH = 0, ENGLISH = 1, LANGUAGE_COUNT };

struct LevelText {
  const char *title;
  const char *color;  // the OLED has one color, so the banner names it
  const char *message;
};

struct Texts {
  // Readings
  const char *temperature;
  const char *altitude;
  const char *simulatedFormat;

  // Button messages
  const char *sleptHereQuestion;
  const char *recordingFormat;
  const char *releaseToCancel;
  const char *nightRecorded;
  const char *saveFailed;
  const char *sleptAtFormat;
  const char *newDay;
  const char *noAltitude;
  const char *notRecorded;
  const char *checkSensor;
  const char *languageLabel;
  const char *languageName;
  const char *boardLabel;
  const char *linkCodeLabel;

  // Alert details
  LevelText levels[5];
  const char *disclaimer;
  const char *restNight;
  const char *adviceModerate[2];
  const char *adviceModerateHigh[2];
  const char *adviceCommon[5];
  const char *simulationPrefix;
  const char *sleptFormat;
  const char *sleptUnknown;
  const char *maxAndHereFormat;
  const char *nightsFormat;
  const char *accumulatedFormat;
  const char *nightOverdue;
};

const Texts TEXTS[LANGUAGE_COUNT] = {
    // ---------- Spanish ----------
    {
        "Temperatura",
        "Altitud",
        "Simulado %d/%d",

        "¿Dormiste aquí?",
        "Registrar en %d...",
        "Suelta para cancelar",
        "Noche registrada",
        "Error al guardar",
        "Dormí a %d m",
        "Empieza un nuevo día",
        "Sin altitud",
        "No se registró",
        "Revisa el sensor",
        "Idioma",
        "Español",
        "Nombre en la app:",
        "Código para la app:",

        {
            {"1 OK", "VERDE", "Sin riesgo significativo por altitud."},
            {"2 INFO", "AZUL",
             "Altitud moderada. Es normal sentir fatiga leve o falta de aire al esfuerzo "
             "durante las primeras 24-48 horas."},
            {"3 PRECAUCIÓN", "AMARILLO",
             "Ascenso exigente o en zona de alta altitud. Mantén ritmo lento, hidrátate "
             "bien y vigila síntomas como dolor de cabeza o mareo."},
            {"4 ALTO RIESGO", "NARANJA",
             "Salto brusco en muy alta altitud. Alta probabilidad de mal de altura al "
             "dormir aquí. Se recomienda agregar una noche intermedia."},
            {"5 CRÍTICO", "ROJO",
             "Altitud extrema (> 5.500 m). Requiere plan de aclimatación estricto y "
             "supervisión experta."},
        },
        "Aviso: Esta herramienta es únicamente informativa y no reemplaza el criterio "
        "médico. Ante síntomas graves (dolor de cabeza intenso, náuseas, confusión o "
        "falta de aire en reposo), desciende de inmediato.",
        "Has acumulado +1.000 m de ascenso por encima de 3.000 m. Se recomienda pasar "
        "una noche adicional a esta misma altitud antes de seguir subiendo.",
        {
            "Qué esperar: fatiga rápida al caminar, leve dolor de cabeza, falta de aire en "
            "escaleras y sueño ligero la primera noche.",
            "Para suavizar la subida: pasa antes una noche en Bogotá (2.640 m).",
        },
        {
            "Qué esperar: más riesgo de dolor de cabeza intenso, mareos, náuseas y "
            "palpitaciones si subes sin paradas.",
            "Sube por etapas: 1 o 2 noches antes en Bucaramanga (959 m) o Pamplona (2.300 m).",
        },
        {
            "URGENTE: baja y busca un médico si hay falta de aire en reposo, confusión, tos "
            "con espuma o no caminas en línea recta.",
            "Primeras 48 horas: evita caminatas exigentes, cargar peso y ejercicio intenso.",
            "Bebe agua y come ligero. Evita alcohol y tabaco los dos primeros días.",
            "Abrígate por capas: ropa térmica e impermeable.",
            "Si tienes enfermedad del corazón, pulmonar grave o anemia: consulta al médico "
            "antes de viajar.",
        },
        "Simulación, no es real: ",
        "Dormí: %d m",
        "Dormí: sin registrar",
        "Máx %d / aquí %d m",
        "Noches > 2.500 m: %d",
        "Acum. > 3.000 m: %d m",
        "+24 h: registra la noche",
    },
    // ---------- English ----------
    {
        "Temperature",
        "Altitude",
        "Simulated %d/%d",

        "Did you sleep here?",
        "Recording in %d...",
        "Release to cancel",
        "Night recorded",
        "Could not save",
        "Slept at %d m",
        "A new day starts",
        "No altitude",
        "Not recorded",
        "Check the sensor",
        "Language",
        "English",
        "Name in the app:",
        "Code for the app:",

        {
            {"1 OK", "GREEN", "No significant altitude risk."},
            {"2 INFO", "BLUE",
             "Moderate altitude. Mild fatigue or shortness of breath on exertion is normal "
             "during the first 24-48 hours."},
            {"3 CAUTION", "YELLOW",
             "Demanding ascent or high altitude area. Keep a slow pace, stay well hydrated "
             "and watch for symptoms such as headache or dizziness."},
            {"4 HIGH RISK", "ORANGE",
             "Abrupt jump at very high altitude. High probability of altitude sickness if "
             "you sleep here. Adding an intermediate night is recommended."},
            {"5 CRITICAL", "RED",
             "Extreme altitude (> 5,500 m). Requires a strict acclimatization plan and "
             "expert supervision."},
        },
        "Notice: This tool is for information only and does not replace medical judgment. "
        "If you have severe symptoms (intense headache, nausea, confusion or shortness of "
        "breath at rest), descend immediately.",
        "You have accumulated +1,000 m of ascent above 3,000 m. Spending an additional "
        "night at this same altitude is recommended before going higher.",
        {
            "What to expect: quick fatigue when walking, mild headache, shortness of breath "
            "on stairs and light sleep the first night.",
            "For a smoother ascent: spend a night in Bogotá (2,640 m) first.",
        },
        {
            "What to expect: higher risk of intense headache, dizziness, nausea and "
            "palpitations if you go up without stops.",
            "Go up in stages: 1 or 2 nights first in Bucaramanga (959 m) or Pamplona (2,300 m).",
        },
        {
            "URGENT: go down and get medical help for shortness of breath at rest, "
            "confusion, frothy cough or if you cannot walk in a straight line.",
            "First 48 hours: avoid demanding walks, carrying weight and intense exercise.",
            "Drink water and eat light. Avoid alcohol and tobacco for the first two days.",
            "Dress in layers: thermal and waterproof clothing.",
            "If you have heart disease, severe lung disease or anemia: see a doctor before "
            "you travel.",
        },
        "Simulation, not real: ",
        "Slept: %d m",
        "Slept: not recorded",
        "Max %d / here %d m",
        "Nights > 2,500 m: %d",
        "Gain > 3,000 m: %d m",
        "+24 h: record the night",
    },
};

inline Language &currentLanguage() {
  static Language language = SPANISH;  // default
  return language;
}

inline const Texts &texts() { return TEXTS[currentLanguage()]; }

inline void setLanguage(Language language) {
  currentLanguage() = language < LANGUAGE_COUNT ? language : SPANISH;
}

inline void switchLanguage() { setLanguage(currentLanguage() == SPANISH ? ENGLISH : SPANISH); }
