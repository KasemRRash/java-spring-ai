# Generative KI mit Java und Spring AI

Wie wird aus einer Besprechungsnotiz eine Aufgabenliste, die eine Java-Anwendung weiterverarbeiten kann? In diesem Lernprojekt habe ich denselben Anwendungsfall auf drei Arten umgesetzt. Die API kann eine Zusammenfassung als Text liefern, sie während der Generierung streamen oder Aufgaben und Entscheidungen als Java-Objekte zurückgeben. Die Antworten erzeugt ein lokal über Ollama betriebenes Sprachmodell.

## Mein Kursabschluss

Ich habe den Udemy-Kurs **Complete GenAI with Java & Spring AI: LLMs, RAG, AI Agents** von Ali Gelenler und EA Algorithm abgeschlossen. Die Bescheinigung für Kasem Rashrash ist auf den **1. Dezember 2026** datiert und weist **27,5 Stunden** aus. [Abschlussbescheinigung ansehen](https://ude.my/UC-2b8d5ed7-6a32-41e7-89c3-ae94049a9d99)

## Architektur der Anwendung

```mermaid
flowchart LR
    U["HTTP-Client"] -->|"POST mit Text"| C["Spring MVC · REST-Controller"]
    C -->|"System-Prompt und Nutzereingabe"| A["Spring AI · ChatClient"]
    A --> M["OllamaChatModel"]
    M -->|"HTTP · Port 11434"| O["Ollama · mistral:7b"]
    C -->|"Text, JSON oder Event-Stream"| U
```

Die Anwendung läuft auf Port `8085`. Spring injiziert denselben `ChatClient` unter den Namen `ollamaChatClient` und `openAIChatClient`. Deshalb verwenden auch die Routen unter `/api/openai/chat` das konfigurierte Ollama-Modell. Der zusätzliche Controller für Docker Model Runner ist standardmäßig deaktiviert. [Client-Konfiguration](src/main/java/com/java_spring_ai/config/AIProviderConfig.java) · [Anwendungskonfiguration](src/main/resources/application.yaml)

## Was ich im Projekt gelernt habe

| Lerninhalt | Umsetzung im Projekt |
| --- | --- |
| Prompts für eine konkrete Aufgabe formulieren | Für den E-Mail-Entwurf legt der System-Prompt Ton und Stil fest. Für Besprechungsnotizen setze ich den übermittelten Text in die Vorlage `{meetingNotes}` ein und fordere getrennte Abschnitte für Aufgaben und Entscheidungen an. |
| Antworten schrittweise ausliefern | Mit `.stream().content()` erhalte ich Textfragmente als `Flux<String>`. Der Controller bündelt bis zu 40 Fragmente oder wartet bis zu 200 Millisekunden und liefert das Ergebnis als Server-Sent Events aus. |
| Modellantworten in Java weiterverarbeiten | Für dieselben Notizen fordert der Prompt drei Zusammenfassungsvarianten an. Spring AI liest sie als `List<SummarizationResponse>` ein. Der Record definiert `actionItems`, `decisions` und `errorMessage`. Beim Einlesen ist die Schemaprüfung aktiviert. |
| Modellparameter konfigurieren | Modellname, Temperatur und Ausgabelimit stehen zentral in der YAML-Konfiguration. Damit kann ich die Generierung für mehrere Endpunkte gemeinsam anpassen. |

Die drei Antwortwege lassen sich direkt im Code vergleichen. [OllamaChatController](src/main/java/com/java_spring_ai/ollama/OllamaChatController.java) · [SummarizationResponse](src/main/java/com/java_spring_ai/ollama/dto/response/SummarizationResponse.java)

## Weitere Architekturen aus dem Kurs

**Retrieval-Augmented Generation (RAG)** und **KI-Agenten** gehören zum Themenumfang des Zertifikats. Die folgenden Skizzen erklären die Konzepte. Der Projektcode oben demonstriert den direkten Aufruf eines Sprachmodells.

### RAG für Fragen zu eigenen Dokumenten

```mermaid
flowchart LR
    D["Dokumente"] --> T["Textabschnitte"] --> E["Embeddings"] --> I["Vektorindex"]
    F["Frage"] --> S["Ähnlichkeitssuche"]
    I --> S
    S --> K["Passende Textabschnitte"]
    F --> P["Prompt"]
    K --> P --> L["Sprachmodell"] --> A["Antwort"]
```

Bei einer Frage nach einem früheren Beschluss sucht die Anwendung zuerst passende Passagen in den gespeicherten Protokollen. Sie gibt diese zusammen mit der Frage an das Modell. Ob die Antwort den Beschluss korrekt wiedergibt, hängt damit auch davon ab, welche Passage die Suche findet.

### Agent mit Werkzeugaufruf

```mermaid
flowchart LR
    F["Auftrag"] --> M["Modell"]
    M -->|"Werkzeugaufruf anfordern"| A["Java-Anwendung"]
    A --> W["Freigegebenes Werkzeug"]
    W -->|"Ergebnis"| M
    M -->|"Auftrag beantwortet"| R["Antwort"]
```

Bei der Frage „Welche Aufgaben aus dem Protokoll sind noch offen?“ könnte das Modell den aktuellen Status über ein Werkzeug anfordern. Die Anwendung führt die Abfrage im Aufgabensystem aus und gibt das Ergebnis an das Modell zurück. So kann die Antwort auch Änderungen seit der Besprechung berücksichtigen.

## Lokal ausprobieren

Voraussetzungen sind ein JDK 25 und ein laufender Ollama-Dienst auf `localhost:11434`. Das Projekt verwendet Spring Boot 4.1.0, Spring AI 2.0.0 und den mitgelieferten Maven Wrapper.

Im Projektverzeichnis unter PowerShell das Modell laden und die Anwendung starten:

```powershell
ollama pull mistral:7b
.\mvnw.cmd spring-boot:run
```

In einem zweiten PowerShell-Fenster dieselbe Notiz zunächst als Text zusammenfassen und anschließend die Entscheidungen aus den strukturierten Varianten auslesen:

```powershell
$basis = 'http://localhost:8085/api/ollama/chat'
$notiz = 'Das Team verschiebt den Start auf Montag. Lea informiert bis Freitag den Support.'
Invoke-RestMethod "$basis/summarize-meeting-notes" -Method Post -ContentType 'text/plain' -Body $notiz
$varianten = Invoke-RestMethod "$basis/summarize-meeting-notes-structured-list" -Method Post -ContentType 'text/plain' -Body $notiz
$varianten | ForEach-Object { $_.decisions }
```
