import javafx.animation.*;
import javafx.application.Application;
import javafx.beans.property.*;
import javafx.collections.*;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;









// ══════════════════════════════════════════════════════════════════
//  Grand Aurelia Hotel — Management Suite
//  Persistence: single JSON flat-file  →  hotel_data.json
//  Format:
//  {
//    "rooms": [ { id, type, price, floor, amenities, status,
//                 guestName, guestEmail, guestPhone,
//                 checkInDate, checkOutDate, nights, notes } , … ],
//    "logs":  [ { roomId, issue, priority, status, date } , … ]
//  }
// ══════════════════════════════════════════════════════════════════
public class App extends Application {

    // ── Persistence path ──────────────────────────────────────────
    private static final Path DB = Paths.get("hotel_data.json");

    // ── Theme State ───────────────────────────────────────────────
    private boolean isDark = true;
    private Scene scene;
    private TableView<Room> recentTable;

    // ── Data Model ────────────────────────────────────────────────
    public static class Room {
        final IntegerProperty id;
        final StringProperty type;
        final DoubleProperty price;
        final StringProperty status;
        final StringProperty floor;
        final StringProperty amenities;
        final StringProperty guestName = new SimpleStringProperty("-");
        final StringProperty guestEmail = new SimpleStringProperty("-");
        final StringProperty guestPhone = new SimpleStringProperty("-");
        final StringProperty checkInDate = new SimpleStringProperty("-");
        final StringProperty checkOutDate = new SimpleStringProperty("-");
        final IntegerProperty nights = new SimpleIntegerProperty(0);
        final StringProperty notes = new SimpleStringProperty("");

        Room(int id, String type, double price, String floor, String amenities) {
            this.id = new SimpleIntegerProperty(id);
            this.type = new SimpleStringProperty(type);
            this.price = new SimpleDoubleProperty(price);
            this.status = new SimpleStringProperty("Available");
            this.floor = new SimpleStringProperty(floor);
            this.amenities = new SimpleStringProperty(amenities);
        }

        public int getId() {
            return id.get();
        }

        public String getType() {
            return type.get();
        }

        public double getPrice() {
            return price.get();
        }

        public String getStatus() {
            return status.get();
        }

        public String getFloor() {
            return floor.get();
        }

        public String getAmenities() {
            return amenities.get();
        }

        public String getGuestName() {
            return guestName.get();
        }

        public String getGuestEmail() {
            return guestEmail.get();
        }

        public String getGuestPhone() {
            return guestPhone.get();
        }

        public String getCheckInDate() {
            return checkInDate.get();
        }

        public String getCheckOutDate() {
            return checkOutDate.get();
        }

        public int getNights() {
            return nights.get();
        }

        public String getNotes() {
            return notes.get();
        }

        public double getTotalRevenue() {
            return price.get() * nights.get();
        }
        public StringProperty statusProperty() {
    return status;
}

        /** Serialise to a JSON object string (no external library). */
        String toJson() {
            return "{"
                    + jInt("id", id.get()) + ","
                    + jStr("type", type.get()) + ","
                    + jDbl("price", price.get()) + ","
                    + jStr("floor", floor.get()) + ","
                    + jStr("amenities", amenities.get()) + ","
                    + jStr("status", status.get()) + ","
                    + jStr("guestName", guestName.get()) + ","
                    + jStr("guestEmail", guestEmail.get()) + ","
                    + jStr("guestPhone", guestPhone.get()) + ","
                    + jStr("checkInDate", checkInDate.get()) + ","
                    + jStr("checkOutDate", checkOutDate.get()) + ","
                    + jInt("nights", nights.get()) + ","
                    + jStr("notes", notes.get())
                    + "}";
        }

        /** Restore a Room from the parsed key-value map. */
        static Room fromMap(Map<String, String> m) {
            Room r = new Room(
                    intOf(m, "id"), m.get("type"), dblOf(m, "price"),
                    m.get("floor"), m.get("amenities"));
            r.status.set(m.getOrDefault("status", "Available"));
            r.guestName.set(m.getOrDefault("guestName", "-"));
            r.guestEmail.set(m.getOrDefault("guestEmail", "-"));
            r.guestPhone.set(m.getOrDefault("guestPhone", "-"));
            r.checkInDate.set(m.getOrDefault("checkInDate", "-"));
            r.checkOutDate.set(m.getOrDefault("checkOutDate", "-"));
            r.nights.set(intOf(m, "nights"));
            r.notes.set(m.getOrDefault("notes", ""));
            return r;
        }
    }

    public static class MaintenanceLog {
        final StringProperty roomId;
        final StringProperty issue;
        final StringProperty status;
        final StringProperty date;
        final StringProperty priority;

        MaintenanceLog(String roomId, String issue, String priority) {
            this.roomId = new SimpleStringProperty(roomId);
            this.issue = new SimpleStringProperty(issue);
            this.status = new SimpleStringProperty("Open");
            this.date = new SimpleStringProperty(LocalDate.now().toString());
            this.priority = new SimpleStringProperty(priority);
        }

        public String getRoomId() {
            return roomId.get();
        }

        public String getIssue() {
            return issue.get();
        }

        public String getStatus() {
            return status.get();
        }

        public String getDate() {
            return date.get();
        }

        public String getPriority() {
            return priority.get();
        }

        String toJson() {
            return "{"
                    + jStr("roomId", roomId.get()) + ","
                    + jStr("issue", issue.get()) + ","
                    + jStr("priority", priority.get()) + ","
                    + jStr("status", status.get()) + ","
                    + jStr("date", date.get())
                    + "}";
        }

        static MaintenanceLog fromMap(Map<String, String> m) {
            MaintenanceLog l = new MaintenanceLog(
                    m.get("roomId"), m.get("issue"), m.get("priority"));
            l.status.set(m.getOrDefault("status", "Open"));
            l.date.set(m.getOrDefault("date", LocalDate.now().toString()));
            return l;
        }
    }

    // ── Guest Review ───────────────────────────────────────────────
    public static class Review {
        final StringProperty guestName;
        final IntegerProperty rating;
        final StringProperty comment;
        final StringProperty date;

        Review(String guestName, int rating, String comment) {
            this.guestName = new SimpleStringProperty(guestName);
            this.rating    = new SimpleIntegerProperty(rating);
            this.comment   = new SimpleStringProperty(comment);
            this.date      = new SimpleStringProperty(LocalDate.now().toString());
        }

        public String getGuestName() { return guestName.get(); }
        public int    getRating()    { return rating.get(); }
        public String getComment()   { return comment.get(); }
        public String getDate()      { return date.get(); }
        public String getStars() {
            return "★".repeat(rating.get()) + "☆".repeat(5 - rating.get());
        }
    }

    // ── Live data ─────────────────────────────────────────────────
    private final ObservableList<Room> masterData = FXCollections.observableArrayList();
    
    private final ObservableList<MaintenanceLog> maintenanceLogs = FXCollections.observableArrayList();
    private final ObservableList<Review>          reviews         = FXCollections.observableArrayList();
    private final TableView<Room> roomTable = new TableView<>(masterData);
    private final TableView<MaintenanceLog> maintTable = new TableView<>(maintenanceLogs);

    private final Label statTotal = new Label("0");
    private final Label statOccupied = new Label("0");
    private final Label statAvail = new Label("0");
    private final Label statRevenue = new Label("Rs.0");

    // ── Start ─────────────────────────────────────────────────────
    @Override
    public void start(Stage stage) {
        try {
        javafx.scene.text.Font.loadFont(
            new FileInputStream("Orbitron-VariableFont_wght.ttf"), 14
        );
    } catch (Exception e) {
        System.out.println("Font not loaded");
    }
        loadFromFile(); // restore persisted data (or seed if first run)

        TabPane nav = new TabPane();
        nav.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        nav.getTabs().addAll(
                tab("⬛ Dashboard", createDashboard()),
                tab("🏨 Rooms", createInventoryTab()),
                tab("👤 Guests", createCustomerTab()),
                tab("🔍 Search", createSearchTab()),
                tab("🔧 Maintenance", createMaintenanceTab()),
                tab("🌸 Hotel & Reviews", createHotelInfoTab()));

        scene = new Scene(nav, 1200, 780);
        applyTheme();
        stage.setTitle("✦ Grand Aurelia — Management Suite");
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> saveToFile()); // auto-save on close
        stage.show();
        updateStats();
        fadeIn(nav);
    }

    // ════════════════════════════════════════════════════════════════
    // PERSISTENCE — save / load hotel_data.json
    // ════════════════════════════════════════════════════════════════

    /** Serialise all rooms and logs into hotel_data.json. */
    void saveToFile() {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");

        sb.append("  \"rooms\": [\n");
        for (int i = 0; i < masterData.size(); i++) {
            sb.append("    ").append(masterData.get(i).toJson());
            if (i < masterData.size() - 1)
                sb.append(",");
            sb.append("\n");
        }
        sb.append("  ],\n");

        sb.append("  \"logs\": [\n");
        for (int i = 0; i < maintenanceLogs.size(); i++) {
            sb.append("    ").append(maintenanceLogs.get(i).toJson());
            if (i < maintenanceLogs.size() - 1)
                sb.append(",");
            sb.append("\n");
        }
        sb.append("  ]\n");
        sb.append("}\n");

        try {
            Files.writeString(DB, sb.toString());
        } catch (IOException ex) {
            showMsg("Save Error", "Could not write " + DB + ":\n" + ex.getMessage());
        }
    }

    /** Load hotel_data.json; if missing or corrupt, seed demo data. */
    private void loadFromFile() {
        if (!Files.exists(DB)) {
            seedDemoData();
            saveToFile();
            return;
        }
        try {
            String raw = Files.readString(DB);
            List<Map<String, String>> rooms = parseJsonArray(raw, "rooms");
            List<Map<String, String>> logs = parseJsonArray(raw, "logs");
            rooms.forEach(m -> masterData.add(Room.fromMap(m)));
            logs.forEach(m -> maintenanceLogs.add(MaintenanceLog.fromMap(m)));
            if (masterData.isEmpty()) {
                masterData.clear();
                maintenanceLogs.clear();
                seedDemoData();
                saveToFile();
            }
        } catch (Exception ex) {
            masterData.clear();
            maintenanceLogs.clear();
            seedDemoData();
            saveToFile();
            showMsg("Load Warning", "Data file was unreadable and has been reset to defaults.");
        }
    }

    // ════════════════════════════════════════════════════════════════
    // MINIMAL JSON PARSER (zero external dependencies)
    // Handles the exact format produced by toJson().
    // ════════════════════════════════════════════════════════════════

    static List<Map<String, String>> parseJsonArray(String json, String arrayName) {
        List<Map<String, String>> result = new ArrayList<>();
        String marker = "\"" + arrayName + "\"";
        int start = json.indexOf(marker);
        if (start < 0)
            return result;
        int arrStart = json.indexOf('[', start);
        if (arrStart < 0)
            return result;
        int arrEnd = json.indexOf(']', arrStart);
        if (arrEnd < 0)
            return result;

        String array = json.substring(arrStart + 1, arrEnd);
        String[] rawObjects = array.split("\\},\\s*\\{");
        for (String obj : rawObjects) {
            obj = obj.replaceAll("^\\s*\\{?", "").replaceAll("\\}?\\s*Rs.", "").trim();
            if (!obj.isEmpty())
                result.add(parseJsonObject(obj));
        }
        return result;
    }

    static Map<String, String> parseJsonObject(String obj) {
        Map<String, String> map = new LinkedHashMap<>();
        int i = 0, len = obj.length();
        while (i < len) {
            while (i < len && (obj.charAt(i) == ',' || Character.isWhitespace(obj.charAt(i))))
                i++;
            if (i >= len || obj.charAt(i) != '"') {
                i++;
                continue;
            }
            i++;
            int keyStart = i;
            while (i < len && obj.charAt(i) != '"')
                i++;
            String key = obj.substring(keyStart, i);
            i++;
            while (i < len && (obj.charAt(i) == ':' || Character.isWhitespace(obj.charAt(i))))
                i++;
            if (i >= len)
                break;
            String value;
            if (obj.charAt(i) == '"') {
                i++;
                StringBuilder sb = new StringBuilder();
                while (i < len) {
                    char c = obj.charAt(i);
                    if (c == '\\' && i + 1 < len) {
                        char nx = obj.charAt(i + 1);
                        if (nx == '"') {
                            sb.append('"');
                            i += 2;
                        } else if (nx == '\\') {
                            sb.append('\\');
                            i += 2;
                        } else if (nx == 'n') {
                            sb.append('\n');
                            i += 2;
                        } else {
                            sb.append(c);
                            i++;
                        }
                    } else if (c == '"') {
                        i++;
                        break;
                    } else {
                        sb.append(c);
                        i++;
                    }
                }
                value = sb.toString();
            } else {
                int numStart = i;
                while (i < len && obj.charAt(i) != ',' && obj.charAt(i) != '}'
                        && !Character.isWhitespace(obj.charAt(i)))
                    i++;
                value = obj.substring(numStart, i).trim();
            }
            if (!key.isEmpty())
                map.put(key, value);
        }
        return map;
    }

    // ── JSON write helpers ────────────────────────────────────────
    static String jStr(String k, String v) {
        if (v == null)
            v = "";
        v = v.replace("\\", "\\\\").replace("\"", "\\\"");
        return "\"" + k + "\": \"" + v + "\"";
    }

    static String jInt(String k, int v) {
        return "\"" + k + "\": " + v;
    }

    static String jDbl(String k, double v) {
        return "\"" + k + "\": " + v;
    }

    static int intOf(Map<String, String> m, String k) {
        try {
            return Integer.parseInt(m.getOrDefault(k, "0"));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static double dblOf(Map<String, String> m, String k) {
        try {
            return Double.parseDouble(m.getOrDefault(k, "0"));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ════════════════════════════════════════════════════════════════
    // SEED DATA (only used when hotel_data.json does not exist yet)
    // ════════════════════════════════════════════════════════════════
    private void seedDemoData() {
        masterData.addAll(
                new Room(101, "Single", 120, "1st", "WiFi, TV"),
                new Room(102, "Double", 180, "1st", "WiFi, TV, Mini-bar"),
                new Room(201, "Deluxe", 280, "2nd", "WiFi, TV, Jacuzzi"),
                new Room(202, "Double", 185, "2nd", "WiFi, TV"),
                new Room(301, "Presidential Suite", 650, "3rd", "WiFi, TV, Kitchen, Pool View"),
                new Room(302, "Deluxe", 295, "3rd", "WiFi, TV, Balcony"),
                new Room(401, "Single", 125, "4th", "WiFi, TV"),
                new Room(402, "Double", 190, "4th", "WiFi, TV, Sea View"));
        Room r1 = masterData.get(1);
        r1.status.set("Occupied");
        r1.guestName.set("Priya Sharma");
        r1.guestEmail.set("priya@example.com");
        r1.guestPhone.set("+91-9876543210");
        r1.checkInDate.set("2025-07-01");
        r1.checkOutDate.set("2025-07-04");
        r1.nights.set(3);
        Room r2 = masterData.get(4);
        r2.status.set("Occupied");
        r2.guestName.set("James Whitmore");
        r2.guestEmail.set("james@example.com");
        r2.guestPhone.set("+1-555-0192");
        r2.checkInDate.set("2025-07-03");
        r2.checkOutDate.set("2025-07-08");
        r2.nights.set(5);
        maintenanceLogs.add(new MaintenanceLog("201", "AC not cooling", "High"));
        maintenanceLogs.add(new MaintenanceLog("401", "Leaking faucet", "Medium"));
    }

    // ════════════════════════════════════════════════════════════════
    // UI — DASHBOARD
    // ════════════════════════════════════════════════════════════════
    private VBox createDashboard() {
        VBox root = new VBox(22);
        root.setPadding(new Insets(30, 36, 36, 36));

        // ── Animated hotel banner ──────────────────────────────────

        // Spinning sparkle + big title
        Label sparkle = new Label("✦");
        sparkle.setStyle("-fx-font-size:34px; -fx-text-fill:#ff4df0;");
        RotateTransition spin = new RotateTransition(Duration.seconds(5), sparkle);
        spin.setByAngle(360); spin.setCycleCount(Animation.INDEFINITE);
        spin.setInterpolator(javafx.animation.Interpolator.LINEAR); spin.play();

        Label title = new Label("GRAND AURELIA");
        title.setStyle("-fx-font-size:36px; -fx-text-fill:#ff4df0; -fx-font-family:'Orbitron'; -fx-font-weight:bold;");
        FadeTransition glow = new FadeTransition(Duration.seconds(2.0), title);
        glow.setFromValue(0.5); glow.setToValue(1.0);
        glow.setCycleCount(Animation.INDEFINITE); glow.setAutoReverse(true); glow.play();

        // Right-side sparkle decorations
        Label sp2 = new Label("✿");
        sp2.setStyle("-fx-font-size:22px; -fx-text-fill:#b39dff;");
        Label sp3 = new Label("✦");
        sp3.setStyle("-fx-font-size:16px; -fx-text-fill:#F6A623;");
        TranslateTransition sp2float = new TranslateTransition(Duration.seconds(1.8), sp2);
        sp2float.setFromY(0); sp2float.setToY(-8); sp2float.setCycleCount(Animation.INDEFINITE);
        sp2float.setAutoReverse(true); sp2float.setInterpolator(javafx.animation.Interpolator.EASE_BOTH); sp2float.play();
        TranslateTransition sp3float = new TranslateTransition(Duration.seconds(2.3), sp3);
        sp3float.setFromY(0); sp3float.setToY(-6); sp3float.setCycleCount(Animation.INDEFINITE);
        sp3float.setAutoReverse(true); sp3float.setInterpolator(javafx.animation.Interpolator.EASE_BOTH); sp3float.play();

        HBox titleRow = new HBox(10, sparkle, title, sp2, sp3);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        Label subtitle = new Label("🏨  Hotel Management Suite  —  Where Luxury Meets Efficiency  🌸");
        subtitle.setStyle("-fx-font-size:12px; -fx-text-fill:#858ea8; -fx-font-style:italic;");
        TranslateTransition subfloat = new TranslateTransition(Duration.seconds(2.6), subtitle);
        subfloat.setFromY(0); subfloat.setToY(-5); subfloat.setCycleCount(Animation.INDEFINITE);
        subfloat.setAutoReverse(true); subfloat.setInterpolator(javafx.animation.Interpolator.EASE_BOTH); subfloat.play();

        VBox bannerInner = new VBox(6, titleRow, subtitle);
        bannerInner.setPadding(new Insets(22, 28, 22, 28));
        bannerInner.setStyle(
            "-fx-background-color:linear-gradient(to right, #1a1040, #201535, #180e2e);" +
            "-fx-background-radius:20;" +
            "-fx-border-color:#ff4df055; -fx-border-radius:20; -fx-border-width:1.5;" +
            "-fx-effect:dropshadow(gaussian,rgba(255,77,240,0.30),28,0,0,6);");
        // Slide banner in from top
        bannerInner.setOpacity(0);
        FadeTransition bannerFade = new FadeTransition(Duration.millis(700), bannerInner);
        bannerFade.setFromValue(0); bannerFade.setToValue(1); bannerFade.play();
        TranslateTransition bannerSlide = new TranslateTransition(Duration.millis(700), bannerInner);
        bannerSlide.setFromY(-22); bannerSlide.setToY(0);
        bannerSlide.setInterpolator(javafx.animation.Interpolator.EASE_OUT); bannerSlide.play();

        // ── Rotating inspirational quote strip ─────────────────────
        String[] quotes = {
            "✨  Every guest is a star — shine bright!",
            "💖  Happy staff, happy guests, happy hotel!",
            "🌸  Kindness is always in season.",
            "🌟  Small details make a big difference.",
            "🏨  Home away from home — make it magical!"
        };
        final int[] qi = {0};
        Label quoteLbl = new Label(quotes[0]);
        quoteLbl.setStyle("-fx-font-size:12px; -fx-text-fill:#c9b8ff; -fx-font-style:italic;");
        quoteLbl.setAlignment(Pos.CENTER);
        quoteLbl.setMaxWidth(Double.MAX_VALUE);
        HBox quoteStrip = new HBox(quoteLbl);
        quoteStrip.setAlignment(Pos.CENTER);
        quoteStrip.setPadding(new Insets(10, 20, 10, 20));
        quoteStrip.setStyle(
            "-fx-background-color:#160e28;" +
            "-fx-background-radius:30;" +
            "-fx-border-color:#b39dff44; -fx-border-radius:30; -fx-border-width:1;");
        // Cycle quotes every 4 seconds
        Timeline quoteCycle = new Timeline(new KeyFrame(Duration.seconds(4), ev -> {
            FadeTransition fadeOut = new FadeTransition(Duration.millis(400), quoteLbl);
            fadeOut.setFromValue(1); fadeOut.setToValue(0);
            fadeOut.setOnFinished(x -> {
                qi[0] = (qi[0] + 1) % quotes.length;
                quoteLbl.setText(quotes[qi[0]]);
                FadeTransition fadeIn2 = new FadeTransition(Duration.millis(400), quoteLbl);
                fadeIn2.setFromValue(0); fadeIn2.setToValue(1); fadeIn2.play();
            });
            fadeOut.play();
        }));
        quoteCycle.setCycleCount(Animation.INDEFINITE); quoteCycle.play();

        // ── Cute stat cards ────────────────────────────────────────
        HBox stats = new HBox(16);
        stats.setAlignment(Pos.CENTER);
        HBox.setHgrow(stats, Priority.ALWAYS);

        HBox card1 = statCard("Total Rooms",   statTotal,    "#6C63FF", "🏢");
        HBox card2 = statCard("Occupied",       statOccupied, "#E05C5C", "🛏️");
        HBox card3 = statCard("Available",      statAvail,    "#38B27A", "🌿");
        HBox card4 = statCard("Total Revenue",  statRevenue,  "#F6A623", "💰");
        stats.getChildren().addAll(card1, card2, card3, card4);

        // Staggered bounce-in
        int[] delays = {0, 130, 260, 390};
        HBox[] cardArr = {card1, card2, card3, card4};
        for (int i = 0; i < cardArr.length; i++) {
            HBox c = cardArr[i];
            c.setOpacity(0); c.setScaleX(0.65); c.setScaleY(0.65);
            FadeTransition ft = new FadeTransition(Duration.millis(480), c);
            ft.setFromValue(0); ft.setToValue(1);
            ScaleTransition st = new ScaleTransition(Duration.millis(480), c);
            st.setFromX(0.65); st.setFromY(0.65); st.setToX(1.0); st.setToY(1.0);
            st.setInterpolator(javafx.animation.Interpolator.EASE_OUT);
            ParallelTransition pt = new ParallelTransition(ft, st);
            pt.setDelay(Duration.millis(delays[i])); pt.play();
        }
        // Hover lift + glow
        for (HBox c : cardArr) {
            c.setOnMouseEntered(e -> {
                ScaleTransition s = new ScaleTransition(Duration.millis(160), c);
                s.setToX(1.05); s.setToY(1.05); s.play();
            });
            c.setOnMouseExited(e -> {
                ScaleTransition s = new ScaleTransition(Duration.millis(160), c);
                s.setToX(1.0); s.setToY(1.0); s.play();
            });
        }

        // ── Quick-action pill buttons ──────────────────────────────
        Label actionTitle = new Label("✨  Quick Actions");
        actionTitle.setStyle("-fx-font-size:13px; -fx-font-weight:bold; -fx-text-fill:#c9b8ff;");

        Button qSave  = pillBtn("💾  Save Data",      "#38B27A");
        Button qRooms = pillBtn("🏨  View Rooms",      "#6C63FF");
        Button qGuest = pillBtn("👤  Check-In / Out",  "#ff4df0");
        Button qMaint = pillBtn("🔧  Maintenance",     "#F6A623");

        qSave.setOnAction(e  -> { saveToFile(); toast("Saved ✔  hotel_data.json"); });
        // Provide tab-switching convenience: just show a toast since TabPane isn't field-accessible here
        qRooms.setOnAction(e -> toast("👉  Switch to the Rooms tab!"));
        qGuest.setOnAction(e -> toast("👉  Switch to the Guests tab!"));
        qMaint.setOnAction(e -> toast("👉  Switch to the Maintenance tab!"));

        HBox quickRow = new HBox(12, qSave, qRooms, qGuest, qMaint);
        quickRow.setAlignment(Pos.CENTER_LEFT);
        quickRow.setPadding(new Insets(14, 20, 14, 20));
        quickRow.setStyle(
            "-fx-background-color:#160e28;" +
            "-fx-background-radius:16;" +
            "-fx-border-color:#6C63FF44; -fx-border-radius:16; -fx-border-width:1;");

        VBox actionsBox = new VBox(8, actionTitle, quickRow);

        // ── Occupied rooms table ───────────────────────────────────
        Label recentTitle = new Label("🛏️  Currently Occupied Rooms");
        recentTitle.setStyle("-fx-font-size:14px; -fx-font-weight:bold; -fx-text-fill:#e8eaf0;");

        recentTable = new TableView<>();
        FilteredList<Room> occupiedRooms = new FilteredList<>(masterData);
        occupiedRooms.setPredicate(r ->
            r.getStatus() != null && r.getStatus().trim().equalsIgnoreCase("Occupied"));
        recentTable.setItems(occupiedRooms);
        recentTable.getStyleClass().add("glass-table");
        recentTable.setMaxHeight(200);
        recentTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        recentTable.setPlaceholder(new Label("No rooms occupied right now  🌿"));
        recentTable.getColumns().addAll(
            col("Room", "id", 65), col("Type", "type", 120),
            col("Guest", "guestName", 180), col("Check-In", "checkInDate", 130),
            col("Check-Out", "checkOutDate", 130), col("Nights", "nights", 65));
        recentTable.setRowFactory(tv -> new TableRow<>() {
            @Override protected void updateItem(Room r, boolean empty) {
                super.updateItem(r, empty);
                getStyleClass().remove("row-occupied");
                if (!empty && r != null) getStyleClass().add("row-occupied");
            }
        });
        recentTable.setOpacity(0);
        FadeTransition tableFade  = new FadeTransition(Duration.millis(600), recentTable);
        tableFade.setFromValue(0); tableFade.setToValue(1); tableFade.setDelay(Duration.millis(500));
        TranslateTransition tableSlide = new TranslateTransition(Duration.millis(600), recentTable);
        tableSlide.setFromY(18); tableSlide.setToY(0); tableSlide.setDelay(Duration.millis(500));
        tableSlide.setInterpolator(javafx.animation.Interpolator.EASE_OUT);
        new ParallelTransition(tableFade, tableSlide).play();

        // ── Save status row ────────────────────────────────────────
        Button saveBtn = actionBtn("💾  Save Now", "#38B27A");
        Label fileLbl = new Label("→ " + DB.toAbsolutePath());
        fileLbl.getStyleClass().add("subtle-label");
        saveBtn.setOnAction(e -> { saveToFile(); toast("Saved to hotel_data.json ✔"); });
        HBox saveRow = new HBox(14, saveBtn, fileLbl);
        saveRow.setAlignment(Pos.CENTER_LEFT);

        root.getChildren().addAll(
            bannerInner, quoteStrip, stats, actionsBox,
            recentTitle, recentTable, saveRow);
        return root;
    }

    private HBox statCard(String label, Label valueLabel, String accent, String emoji) {
        VBox card = new VBox(6);
        card.setPadding(new Insets(22, 28, 22, 28));
        card.getStyleClass().add("stat-card");
        card.setStyle("-fx-border-color:" + accent + ";-fx-border-width:0 0 0 5;");
        card.setPrefWidth(240);
        Label icon = new Label(emoji);
        icon.setStyle("-fx-font-size:26px;");
        // Gentle float on the emoji icon
        TranslateTransition iconFloat = new TranslateTransition(Duration.seconds(2.0 + Math.random()), icon);
        iconFloat.setFromY(0);
        iconFloat.setToY(-4);
        iconFloat.setCycleCount(Animation.INDEFINITE);
        iconFloat.setAutoReverse(true);
        iconFloat.setInterpolator(javafx.animation.Interpolator.EASE_BOTH);
        iconFloat.play();
        Label lbl = new Label(label);
        lbl.getStyleClass().add("stat-label");
        valueLabel.getStyleClass().add("stat-value");
        valueLabel.setStyle("-fx-text-fill:" + accent + ";");
        card.getChildren().addAll(icon, lbl, valueLabel);
        HBox wrap = new HBox(card);
        HBox.setHgrow(wrap, Priority.ALWAYS);
        return wrap;
    }

    // ════════════════════════════════════════════════════════════════
    // UI — INVENTORY
    // ════════════════════════════════════════════════════════════════
    private VBox createInventoryTab() {
        VBox root = new VBox(20);
        root.setPadding(new Insets(30));

        // Cute animated title
        Label titleIcon = new Label("🏨");
        titleIcon.setStyle("-fx-font-size:28px;");
        TranslateTransition iconBob = new TranslateTransition(Duration.seconds(1.6), titleIcon);
        iconBob.setFromY(0); iconBob.setToY(-6);
        iconBob.setCycleCount(Animation.INDEFINITE); iconBob.setAutoReverse(true);
        iconBob.setInterpolator(javafx.animation.Interpolator.EASE_BOTH); iconBob.play();
        Label title = new Label("Room Inventory");
        title.setStyle("-fx-font-size:26px;-fx-font-weight:bold;-fx-text-fill:#ff4df0;-fx-font-family:'Orbitron';");
        Label titleSub = new Label("Manage all rooms, rates & amenities  ✨");
        titleSub.setStyle("-fx-font-size:12px;-fx-text-fill:#858ea8;-fx-font-style:italic;");
        HBox titleRow = new HBox(10, titleIcon, new VBox(2, title, titleSub));
        titleRow.setAlignment(Pos.CENTER_LEFT);
        // Slide in from left
        titleRow.setOpacity(0);
        FadeTransition tf = new FadeTransition(Duration.millis(600), titleRow);
        tf.setFromValue(0); tf.setToValue(1); tf.play();
        TranslateTransition ts = new TranslateTransition(Duration.millis(600), titleRow);
        ts.setFromX(-24); ts.setToX(0);
        ts.setInterpolator(javafx.animation.Interpolator.EASE_OUT); ts.play();

        TitledPane addPane = new TitledPane("➕  Add New Room", null);
        addPane.setExpanded(false);
        GridPane form = new GridPane();
        form.setHgap(16);
        form.setVgap(14);
        form.setPadding(new Insets(20));

        TextField idIn = field("Room Number");
        ComboBox<String> typeIn = combo("Single", "Double", "Deluxe", "Presidential Suite");
        TextField priceIn = field("Rate / Night (Rs.)");
        TextField floorIn = field("Floor (e.g. 2nd)");
        TextField amenIn = field("Amenities");
        ComboBox<String> statusIn = combo("Available", "Maintenance", "Reserved");

        form.add(lbl("Room #"), 0, 0);
        form.add(idIn, 1, 0);
        form.add(lbl("Type"), 2, 0);
        form.add(typeIn, 3, 0);
        form.add(lbl("Rate"), 0, 1);
        form.add(priceIn, 1, 1);
        form.add(lbl("Floor"), 2, 1);
        form.add(floorIn, 3, 1);
        form.add(lbl("Amenities"), 0, 2);
        form.add(amenIn, 1, 2, 3, 1);
        form.add(lbl("Status"), 0, 3);
        form.add(statusIn, 1, 3);
        Button addBtn = actionBtn("Add Room", "#38B27A");
        Button clrBtn = new Button("Clear");
        clrBtn.getStyleClass().add("btn-ghost");
        form.add(new HBox(12, addBtn, clrBtn), 1, 4, 3, 1);

        addBtn.setOnAction(e -> {
            try {
                Room r = new Room(Integer.parseInt(idIn.getText()), typeIn.getValue(),
                        Double.parseDouble(priceIn.getText()),
                        floorIn.getText().isBlank() ? "1st" : floorIn.getText(),
                        amenIn.getText().isBlank() ? "WiFi" : amenIn.getText());
                r.status.set(statusIn.getValue());
                masterData.add(r);
                updateStats();
                saveToFile(); // ← auto-save
                toast("Room " + r.getId() + " added and saved!");
                idIn.clear();
                priceIn.clear();
                floorIn.clear();
                amenIn.clear();
                addPane.setExpanded(false);
            } catch (NumberFormatException ex) {
                showMsg("Input Error", "Room # and Rate must be numbers.");
            }
        });
        clrBtn.setOnAction(e -> {
            idIn.clear();
            priceIn.clear();
            floorIn.clear();
            amenIn.clear();
        });
        addPane.setContent(form);

        TableView<Room> invTable = new TableView<>(masterData);
        invTable.getStyleClass().add("glass-table");
        invTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(invTable, Priority.ALWAYS);

        TableColumn<Room, String> statusCol = new TableColumn<>("Status");
        statusCol.setPrefWidth(110);
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
        statusCol.setCellFactory(cl -> new TableCell<>() {
            @Override
            protected void updateItem(String s, boolean empty) {
                super.updateItem(s, empty);
                if (empty || s == null) {
                    setGraphic(null);
                    return;
                }
                Label b = new Label(s);
                b.getStyleClass().addAll("status-badge",
                        s.equals("Occupied") ? "badge-occupied"
                                : s.equals("Maintenance") ? "badge-maintenance" : "badge-available");
                setGraphic(b);
                setText(null);
            }
        });
        TableColumn<Room, Void> delCol = new TableColumn<>("Action");
        delCol.setPrefWidth(110);
        delCol.setCellFactory(cl -> new TableCell<>() {
            final Button del = new Button("🗑 Remove");
            {
                del.getStyleClass().add("btn-danger-sm");
                del.setOnAction(e -> {
                    Room r = getTableView().getItems().get(getIndex());
                    if (r.getStatus().equals("Occupied")) {
                        showMsg("Cannot Remove", "Check out guest first.");
                        return;
                    }
                    masterData.remove(r);
                    updateStats();
                    saveToFile(); // ← auto-save
                    toast("Room " + r.getId() + " removed.");
                });
            }

            @Override
            protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                setGraphic(empty ? null : del);
            }
        });
        invTable.getColumns().addAll(col("Room #", "id", 70), col("Type", "type", 130), col("Rate", "price", 100),
                col("Floor", "floor", 75), col("Amenities", "amenities", 200), statusCol, delCol);
        invTable.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Room r, boolean empty) {
                super.updateItem(r, empty);
                getStyleClass().removeAll("row-occupied", "row-maintenance");
                if (!empty && r != null) {
                    if (r.getStatus().equals("Occupied"))
                        getStyleClass().add("row-occupied");
                    else if (r.getStatus().equals("Maintenance"))
                        getStyleClass().add("row-maintenance");
                }
            }
        });
        // Fade-in table
        invTable.setOpacity(0);
        FadeTransition itf = new FadeTransition(Duration.millis(600), invTable);
        itf.setFromValue(0); itf.setToValue(1); itf.setDelay(Duration.millis(200)); itf.play();
        TranslateTransition its = new TranslateTransition(Duration.millis(600), invTable);
        its.setFromY(16); its.setToY(0); its.setDelay(Duration.millis(200));
        its.setInterpolator(javafx.animation.Interpolator.EASE_OUT); its.play();

        root.getChildren().addAll(titleRow, addPane, invTable);
        return root;
    }

    // ════════════════════════════════════════════════════════════════
    // UI — GUESTS
    // ════════════════════════════════════════════════════════════════
    private VBox createCustomerTab() {
        VBox root = new VBox(16);
        root.setPadding(new Insets(28));

        // Cute animated title
        Label titleIcon = new Label("👤");
        titleIcon.setStyle("-fx-font-size:28px;");
        TranslateTransition iconBob = new TranslateTransition(Duration.seconds(1.8), titleIcon);
        iconBob.setFromY(0); iconBob.setToY(-6);
        iconBob.setCycleCount(Animation.INDEFINITE); iconBob.setAutoReverse(true);
        iconBob.setInterpolator(javafx.animation.Interpolator.EASE_BOTH); iconBob.play();
        Label title = new Label("Guest Check-In / Check-Out");
        title.setStyle("-fx-font-size:26px;-fx-font-weight:bold;-fx-text-fill:#ff4df0;-fx-font-family:'Orbitron';");
        Label titleSub = new Label("Select a room, fill in guest details, then check in  🌸");
        titleSub.setStyle("-fx-font-size:12px;-fx-text-fill:#858ea8;-fx-font-style:italic;");
        HBox titleRow2 = new HBox(10, titleIcon, new VBox(2, title, titleSub));
        titleRow2.setAlignment(Pos.CENTER_LEFT);
        titleRow2.setOpacity(0);
        FadeTransition tf2 = new FadeTransition(Duration.millis(600), titleRow2);
        tf2.setFromValue(0); tf2.setToValue(1); tf2.play();
        TranslateTransition ts2 = new TranslateTransition(Duration.millis(600), titleRow2);
        ts2.setFromX(-24); ts2.setToX(0);
        ts2.setInterpolator(javafx.animation.Interpolator.EASE_OUT); ts2.play();
        setupMainTable();
        roomTable.getStyleClass().add("glass-table");
        roomTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(roomTable, Priority.ALWAYS);
        roomTable.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Room r, boolean empty) {
                super.updateItem(r, empty);
                getStyleClass().remove("row-occupied");
                if (!empty && r != null && r.getStatus().equals("Occupied"))
                    getStyleClass().add("row-occupied");
            }
        });
        TitledPane guestPane = new TitledPane("👤  Guest Details", null);
        guestPane.setExpanded(true);
        GridPane gf = new GridPane();
        gf.setHgap(14);
        gf.setVgap(12);
        gf.setPadding(new Insets(18));
        TextField nameIn = field("Full Name *");
        TextField emailIn = field("Email Address");
        TextField phoneIn = field("Phone Number");
        TextField idDocIn = field("ID / Passport No.");
        TextField natIn = field("Nationality");
        ComboBox<String> payIn = combo("Credit Card", "Cash", "Bank Transfer", "UPI");
        DatePicker ciDate = new DatePicker(LocalDate.now());
        DatePicker coDate = new DatePicker(LocalDate.now().plusDays(1));
        TextArea notesIn = new TextArea();
        notesIn.setPromptText("Special requests / notes");
        notesIn.setPrefRowCount(2);
        notesIn.setWrapText(true);
        gf.add(lbl("Name *"), 0, 0);
        gf.add(nameIn, 1, 0);
        gf.add(lbl("Email"), 2, 0);
        gf.add(emailIn, 3, 0);
        gf.add(lbl("Phone"), 0, 1);
        gf.add(phoneIn, 1, 1);
        gf.add(lbl("ID / Passport"), 2, 1);
        gf.add(idDocIn, 3, 1);
        gf.add(lbl("Nationality"), 0, 2);
        gf.add(natIn, 1, 2);
        gf.add(lbl("Payment"), 2, 2);
        gf.add(payIn, 3, 2);
        gf.add(lbl("Check-In"), 0, 3);
        gf.add(ciDate, 1, 3);
        gf.add(lbl("Check-Out"), 2, 3);
        gf.add(coDate, 3, 3);
        gf.add(lbl("Notes"), 0, 4);
        gf.add(notesIn, 1, 4, 3, 1);
        Button checkInBtn = actionBtn("✔ Check In", "#38B27A");
        Button checkOutBtn = actionBtn("✘ Check Out", "#E05C5C");
        Button invoiceBtn = actionBtn("⬇ Download Invoice", "#ff4df0");
        HBox btnRow = new HBox(14, checkInBtn, checkOutBtn, invoiceBtn);
        btnRow.setPadding(new Insets(10, 18, 10, 18));
        checkInBtn.setOnAction(e -> {
            Room r = roomTable.getSelectionModel().getSelectedItem();
            if (r == null) {
                showMsg("Select Room", "Click a room in the table.");
                return;
            }
            if (!r.getStatus().equals("Available")) {
                showMsg("Unavailable", "Room is not available.");
                return;
            }
            if (nameIn.getText().isBlank()) {
                showMsg("Missing Info", "Guest name is required.");
                return;
            }
            long nights = Math.max(1,
                    ciDate.getValue() != null && coDate.getValue() != null
                            ? java.time.temporal.ChronoUnit.DAYS.between(ciDate.getValue(), coDate.getValue())
                            : 1);
            r.status.set("Occupied");
            r.guestName.set(nameIn.getText().trim());
            r.guestEmail.set(emailIn.getText().isBlank() ? "-" : emailIn.getText().trim());
            r.guestPhone.set(phoneIn.getText().isBlank() ? "-" : phoneIn.getText().trim());
            r.checkInDate.set(ciDate.getValue().toString());
            r.checkOutDate.set(coDate.getValue().toString());
            r.nights.set((int) nights);
            r.notes.set(notesIn.getText());
            
            roomTable.refresh();
            
            updateStats();
            saveToFile(); // ← auto-save
            toast("✔ " + nameIn.getText() + " checked into Room " + r.getId());
            nameIn.clear();
            emailIn.clear();
            phoneIn.clear();
            idDocIn.clear();
            natIn.clear();
            notesIn.clear();
        });
        checkOutBtn.setOnAction(e -> {
            Room r = roomTable.getSelectionModel().getSelectedItem();
            if (r == null || !r.getStatus().equals("Occupied")) {
                showMsg("Select Occupied Room", "Select an occupied room.");
                return;
            }
            showInvoice(r);
            r.status.set("Available");
            r.guestName.set("-");
            r.guestEmail.set("-");
            r.guestPhone.set("-");
            r.checkInDate.set("-");
            r.checkOutDate.set("-");
            r.nights.set(0);
            
             roomTable.refresh();
             
            updateStats();
            saveToFile(); // ← auto-save
            toast("✘ Room " + r.getId() + " is now available.");
        });
        invoiceBtn.setOnAction(e -> {
    Room r = roomTable.getSelectionModel().getSelectedItem();

    if (r == null || !r.getStatus().equals("Occupied")) {
        showMsg("Select Room", "Select an occupied room.");
        return;
    }

    try {
        FileWriter writer = new FileWriter("Invoice_Room_" + r.getId() + ".txt");

        writer.write("===== GRAND AURELIA HOTEL =====\n");
        writer.write("Guest: " + r.getGuestName() + "\n");
        writer.write("Room: " + r.getId() + "\n");
        writer.write("Check-In: " + r.getCheckInDate() + "\n");
        writer.write("Check-Out: " + r.getCheckOutDate() + "\n");
        writer.write("Nights: " + r.getNights() + "\n");
        writer.write("Rate: Rs. " + r.getPrice() + "\n");
        writer.write("TOTAL: Rs. " + (r.getPrice() * r.getNights()));

        writer.close();

        toast("Invoice downloaded!");
    } catch (Exception ex) {
        ex.printStackTrace();
    }
});
        guestPane.setContent(new VBox(0, gf, btnRow));
        root.getChildren().addAll(titleRow2, roomTable, guestPane);
        return root;
    }

    private void setupMainTable() {
        TableColumn<Room, String> statusCol = new TableColumn<>("Status");
        statusCol.setPrefWidth(100);
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
        statusCol.setCellFactory(cl -> new TableCell<>() {
            @Override
            protected void updateItem(String s, boolean empty) {
                super.updateItem(s, empty);
                if (empty || s == null) {
                    setGraphic(null);
                    return;
                }
                Label b = new Label(s);
                b.getStyleClass().addAll("status-badge", s.equals("Occupied") ? "badge-occupied" : "badge-available");
                setGraphic(b);
                setText(null);
            }
        });
        roomTable.getColumns().addAll(col("Room", "id", 65), col("Type", "type", 120), col("Rate", "price", 90),
                statusCol,
                col("Guest", "guestName", 160), col("Phone", "guestPhone", 130),
                col("Check-In", "checkInDate", 120), col("Check-Out", "checkOutDate", 120),
                col("Nights", "nights", 65));
    }

    // ════════════════════════════════════════════════════════════════
    // UI — SEARCH
    // ════════════════════════════════════════════════════════════════
    private VBox createSearchTab() {
        VBox root = new VBox(20);
        root.setPadding(new Insets(28));
        // Cute animated title
        Label titleIcon = new Label("\ud83d\udd0d");
        titleIcon.setStyle("-fx-font-size:28px;");
        TranslateTransition iconBob = new TranslateTransition(Duration.seconds(2.0), titleIcon);
        iconBob.setFromY(0); iconBob.setToY(-6);
        iconBob.setCycleCount(Animation.INDEFINITE); iconBob.setAutoReverse(true);
        iconBob.setInterpolator(javafx.animation.Interpolator.EASE_BOTH); iconBob.play();
        Label title = new Label("Search & Filter Rooms");
        title.setStyle("-fx-font-size:26px;-fx-font-weight:bold;-fx-text-fill:#ff4df0;-fx-font-family:'Orbitron';");
        Label titleSub = new Label("Find any room or guest in a flash  \u2728");
        titleSub.setStyle("-fx-font-size:12px;-fx-text-fill:#858ea8;-fx-font-style:italic;");
        HBox titleRow3 = new HBox(10, titleIcon, new VBox(2, title, titleSub));
        titleRow3.setAlignment(Pos.CENTER_LEFT);
        titleRow3.setOpacity(0);
        FadeTransition tf3 = new FadeTransition(Duration.millis(600), titleRow3);
        tf3.setFromValue(0); tf3.setToValue(1); tf3.play();
        TranslateTransition ts3 = new TranslateTransition(Duration.millis(600), titleRow3);
        ts3.setFromX(-24); ts3.setToX(0);
        ts3.setInterpolator(javafx.animation.Interpolator.EASE_OUT); ts3.play();
        TextField searchName = field("Guest Name");
        ComboBox<String> typeF = combo("All Types", "Single", "Double", "Deluxe", "Presidential Suite");
        ComboBox<String> statusF = combo("All Status", "Available", "Occupied", "Maintenance");
        ComboBox<String> floorF = combo("All Floors", "1st", "2nd", "3rd", "4th");
        Button searchBtn = actionBtn("🔍 Search", "#6C63FF");
        Button resetBtn = new Button("Reset");
        resetBtn.getStyleClass().add("btn-ghost");
        HBox filters = new HBox(12, lbl("Name:"), searchName, lbl("Type:"), typeF, lbl("Status:"), statusF,
                lbl("Floor:"), floorF, searchBtn, resetBtn);
        filters.setAlignment(Pos.CENTER_LEFT);
        filters.setPadding(new Insets(14));
        filters.getStyleClass().add("form-card");
        FilteredList<Room> filtered = new FilteredList<>(masterData, r -> true);
        Label count = new Label("🌿  Showing " + masterData.size() + " rooms");
        count.setStyle("-fx-font-size:12px;-fx-text-fill:#858ea8;-fx-font-style:italic;");
        filtered.addListener((javafx.collections.ListChangeListener<Room>) c -> count
                .setText("🌿  Showing " + filtered.size() + " of " + masterData.size() + " rooms"));
        TableView<Room> t = new TableView<>(filtered);
        t.getStyleClass().add("glass-table");
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(t, Priority.ALWAYS);
        t.getColumns().addAll(col("Room #", "id", 65), col("Type", "type", 120), col("Rate", "price", 90),
                col("Status", "status", 100), col("Floor", "floor", 75), col("Amenities", "amenities", 200),
                col("Guest", "guestName", 150));
        Runnable doSearch = () -> {
            String name = searchName.getText().toLowerCase().trim();
            filtered.setPredicate(r -> {
                boolean n = name.isBlank() || r.getGuestName().toLowerCase().contains(name);
                boolean ty = "All Types".equals(typeF.getValue()) || r.getType().equals(typeF.getValue());
                boolean s = "All Status".equals(statusF.getValue()) || r.getStatus().equals(statusF.getValue());
                boolean f = "All Floors".equals(floorF.getValue()) || r.getFloor().equals(floorF.getValue());
                return n && ty && s && f;
            });
        };
        searchBtn.setOnAction(e -> doSearch.run());
        searchName.textProperty().addListener((ob, o, n) -> doSearch.run());
        resetBtn.setOnAction(e -> {
            searchName.clear();
            typeF.setValue("All Types");
            statusF.setValue("All Status");
            floorF.setValue("All Floors");
            doSearch.run();
        });
        root.getChildren().addAll(titleRow3, filters, count, t);
        return root;
    }

    // ════════════════════════════════════════════════════════════════
    // UI — REPORTS
    // ════════════════════════════════════════════════════════════════
    private VBox createReportsTab() {
        VBox root = new VBox(22);
        root.setPadding(new Insets(28));
        Label title = new Label("Analytics & Reports");
        title.getStyleClass().add("page-title");
        PieChart pie = new PieChart();
        pie.setTitle("Occupancy");
        pie.setPrefHeight(280);
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        BarChart<String, Number> bar = new BarChart<>(x, y);
        bar.setTitle("Revenue by Room Type");
        bar.setPrefHeight(280);
        Button refresh = actionBtn("↺ Refresh", "#6C63FF");
        refresh.setOnAction(e -> refreshCharts(pie, bar));
        refreshCharts(pie, bar);
        HBox charts = new HBox(20, pie, bar);
        HBox.setHgrow(pie, Priority.ALWAYS);
        HBox.setHgrow(bar, Priority.ALWAYS);
        root.getChildren().addAll(title, refresh, charts);
        return root;
    }

    private void refreshCharts(PieChart pie, BarChart<String, Number> bar) {
        long av = masterData.stream().filter(r -> r.getStatus().equals("Available")).count();
        long oc = masterData.stream().filter(r -> r.getStatus().equals("Occupied")).count();
        long mn = masterData.stream().filter(r -> r.getStatus().equals("Maintenance")).count();
        pie.getData().setAll(new PieChart.Data("Available(" + av + ")", av),
                new PieChart.Data("Occupied(" + oc + ")", oc), new PieChart.Data("Maintenance(" + mn + ")", mn));
        XYChart.Series<String, Number> s = new XYChart.Series<>();
        s.setName("Revenue");
        for (String tp : new String[] { "Single", "Double", "Deluxe", "Presidential Suite" }) {
            double rev = masterData.stream().filter(r -> r.getType().equals(tp) && r.getStatus().equals("Occupied"))
                    .mapToDouble(Room::getTotalRevenue).sum();
            s.getData().add(new XYChart.Data<>(tp, rev));
        }
        bar.getData().setAll(s);
    }

    // ════════════════════════════════════════════════════════════════
    // UI — MAINTENANCE
    // ════════════════════════════════════════════════════════════════
    private VBox createMaintenanceTab() {
        VBox root = new VBox(20);
        root.setPadding(new Insets(28));

        // Cute animated title
        Label titleIcon = new Label("🔧");
        titleIcon.setStyle("-fx-font-size:28px;");
        TranslateTransition iconBob = new TranslateTransition(Duration.seconds(1.4), titleIcon);
        iconBob.setFromY(0); iconBob.setToY(-6);
        iconBob.setCycleCount(Animation.INDEFINITE); iconBob.setAutoReverse(true);
        iconBob.setInterpolator(javafx.animation.Interpolator.EASE_BOTH); iconBob.play();
        Label title = new Label("Maintenance Logs");
        title.setStyle("-fx-font-size:26px;-fx-font-weight:bold;-fx-text-fill:#ff4df0;-fx-font-family:'Orbitron';");
        Label titleSub = new Label("Log issues, track repairs, keep the hotel sparkling  🌟");
        titleSub.setStyle("-fx-font-size:12px;-fx-text-fill:#858ea8;-fx-font-style:italic;");
        HBox titleRow4 = new HBox(10, titleIcon, new VBox(2, title, titleSub));
        titleRow4.setAlignment(Pos.CENTER_LEFT);
        titleRow4.setOpacity(0);
        FadeTransition tf4 = new FadeTransition(Duration.millis(600), titleRow4);
        tf4.setFromValue(0); tf4.setToValue(1); tf4.play();
        TranslateTransition ts4 = new TranslateTransition(Duration.millis(600), titleRow4);
        ts4.setFromX(-24); ts4.setToX(0);
        ts4.setInterpolator(javafx.animation.Interpolator.EASE_OUT); ts4.play();
        ComboBox<String> roomSel = new ComboBox<>();
        masterData.forEach(r -> roomSel.getItems().add(String.valueOf(r.getId())));
        masterData.addListener((javafx.collections.ListChangeListener<Room>) c -> {
            roomSel.getItems().clear();
            masterData.forEach(r -> roomSel.getItems().add(String.valueOf(r.getId())));
        });
        roomSel.setPromptText("Select Room");
        roomSel.setPrefWidth(120);
        TextField issueIn = field("Describe the issue");
        issueIn.setPrefWidth(280);
        ComboBox<String> priIn = combo("Low", "Medium", "High", "Critical");
        Button logBtn = actionBtn("Log Issue", "#E05C5C");
        HBox form = new HBox(12, lbl("Room:"), roomSel, lbl("Issue:"), issueIn, lbl("Priority:"), priIn, logBtn);
        form.setAlignment(Pos.CENTER_LEFT);
        form.setPadding(new Insets(16));
        form.getStyleClass().add("form-card");
        logBtn.setOnAction(e -> {
            if (roomSel.getValue() == null || issueIn.getText().isBlank()) {
                showMsg("Required", "Select room and describe issue.");
                return;
            }
            maintenanceLogs.add(new MaintenanceLog(roomSel.getValue(), issueIn.getText().trim(),
                    priIn.getValue() == null ? "Medium" : priIn.getValue()));
            issueIn.clear();
            saveToFile(); // ← auto-save
            toast("Maintenance issue logged for Room " + roomSel.getValue());
        });
        maintTable.setItems(maintenanceLogs);
        maintTable.getStyleClass().add("glass-table");
        maintTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(maintTable, Priority.ALWAYS);
        TableColumn<MaintenanceLog, String> priCol = new TableColumn<>("Priority");
        priCol.setPrefWidth(100);
        priCol.setCellValueFactory(new PropertyValueFactory<>("priority"));
        priCol.setCellFactory(cl -> new TableCell<>() {
            @Override
            protected void updateItem(String p, boolean empty) {
                super.updateItem(p, empty);
                if (empty || p == null) {
                    setGraphic(null);
                    return;
                }
                Label b = new Label(p);
                b.getStyleClass().addAll("status-badge",
                        (p.equals("Critical") || p.equals("High")) ? "badge-occupied" : "badge-available");
                setGraphic(b);
                setText(null);
            }
        });
        TableColumn<MaintenanceLog, Void> actCol = new TableColumn<>("Action");
        actCol.setPrefWidth(130);
        actCol.setCellFactory(cl -> new TableCell<>() {
            final Button resolve = new Button("✔ Resolve");
            {
                resolve.getStyleClass().add("btn-success-sm");
                resolve.setOnAction(e -> {
                    MaintenanceLog log = getTableView().getItems().get(getIndex());
                    log.status.set("Resolved");
                    maintTable.refresh();
                    saveToFile(); // ← auto-save
                    toast("Issue resolved for Room " + log.getRoomId());
                });
            }

            @Override
            protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                if (empty) {
                    setGraphic(null);
                    return;
                }
                MaintenanceLog log = getTableView().getItems().get(getIndex());
                Label done = new Label("✔ Done");
                done.getStyleClass().add("subtle-label");
                setGraphic(log.getStatus().equals("Resolved") ? done : resolve);
            }
        });
        maintTable.getColumns().addAll(col("Room", "roomId", 80), col("Issue", "issue", 260), priCol,
                col("Status", "status", 100), col("Date", "date", 130), actCol);
        root.getChildren().addAll(titleRow4, form, maintTable);
        return root;
    }

    // ════════════════════════════════════════════════════════════════
    // UI — HOTEL INFO & GUEST REVIEWS
    // ════════════════════════════════════════════════════════════════
    private javafx.scene.control.ScrollPane createHotelInfoTab() {
        VBox root = new VBox(30);
        root.setPadding(new Insets(36));

        // ── Page title ────────────────────────────────────────────
        Label pageTitle = new Label("✨  Grand Aurelia — Info & Reviews");
        pageTitle.setStyle("-fx-font-size:26px; -fx-font-weight:bold; -fx-text-fill:#ff4df0; -fx-font-family:'Orbitron';");
        FadeTransition titleFade = new FadeTransition(Duration.millis(900), pageTitle);
        titleFade.setFromValue(0); titleFade.setToValue(1); titleFade.play();
        TranslateTransition titleSlide = new TranslateTransition(Duration.millis(700), pageTitle);
        titleSlide.setFromY(-18); titleSlide.setToY(0);
        titleSlide.setInterpolator(javafx.animation.Interpolator.EASE_OUT); titleSlide.play();

        // ── Hotel Info Card ───────────────────────────────────────
        VBox hotelCard = new VBox(16);
        hotelCard.setPadding(new Insets(28));
        hotelCard.setStyle("-fx-background-color:#1e2235;-fx-background-radius:18;"
            + "-fx-border-color:#ff4df055;-fx-border-radius:18;-fx-border-width:1.5;"
            + "-fx-effect:dropshadow(gaussian,rgba(255,77,240,0.22),22,0,0,5);");

        Label hotelName = new Label("🌸  Grand Aurelia Hotel");
        hotelName.setStyle("-fx-font-size:20px;-fx-font-weight:bold;-fx-text-fill:#ff4df0;-fx-font-family:'Orbitron';");

        Label tagline = new Label("✦  Where Every Stay Becomes a Story  ✦");
        tagline.setStyle("-fx-font-size:12px;-fx-text-fill:#858ea8;-fx-font-style:italic;");
        FadeTransition tagPulse = new FadeTransition(Duration.seconds(2.2), tagline);
        tagPulse.setFromValue(0.45); tagPulse.setToValue(1.0);
        tagPulse.setCycleCount(Animation.INDEFINITE); tagPulse.setAutoReverse(true); tagPulse.play();

        javafx.scene.control.Separator sep = new javafx.scene.control.Separator();
        sep.setStyle("-fx-background-color:#ff4df033;");

        GridPane infoGrid = new GridPane();
        infoGrid.setHgap(20); infoGrid.setVgap(16);

        Object[][] rows = {
            {"📍", "Address",                "14B Park Street, Kolkata — 700016\nWest Bengal, India"},
            {"📞", "Reception",              "+91 33 4000 1234"},
            {"🧹", "Housekeeping",           "+91 33 4000 1235"},
            {"🔧", "Maintenance",            "+91 33 4000 1236"},
            {"💬", "Complaints & Feedback",  "+91 33 4000 1237  |  care@grandaurelia.com"},
            {"🚨", "24 / 7 Emergency",       "+91 33 4000 9999"},
            {"⏰", "Check-In / Check-Out",   "Check-In: 2:00 PM   •   Check-Out: 11:00 AM"},
            {"🌐", "Website",               "www.grandaurelia.com"}
        };
        for (int r = 0; r < rows.length; r++) {
            Label icon = infoIcon((String) rows[r][0]);
            VBox infoBox = new VBox(3,
                infoLabel((String) rows[r][1]),
                infoValue((String) rows[r][2]));
            infoGrid.add(icon, 0, r);
            infoGrid.add(infoBox, 1, r);
        }
        hotelCard.getChildren().addAll(hotelName, tagline, sep, infoGrid);

        // ── Write a Review ────────────────────────────────────────
        VBox reviewFormCard = new VBox(16);
        reviewFormCard.setPadding(new Insets(28));
        reviewFormCard.setStyle("-fx-background-color:#1e2235;-fx-background-radius:18;"
            + "-fx-border-color:#6C63FF55;-fx-border-radius:18;-fx-border-width:1.5;"
            + "-fx-effect:dropshadow(gaussian,rgba(108,99,255,0.22),22,0,0,5);");

        Label formTitle = new Label("💌  Share Your Experience");
        formTitle.setStyle("-fx-font-size:17px;-fx-font-weight:bold;-fx-text-fill:#b39dff;-fx-font-family:'Orbitron';");

        // Name field
        TextField reviewName = new TextField();
        reviewName.setPromptText("Your name  🌟");
        reviewName.setPrefWidth(280);

        // Star rating
        int[] selectedRating = {0};
        Label[] stars = new Label[5];
        HBox starRow = new HBox(8);
        starRow.setAlignment(Pos.CENTER_LEFT);
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            stars[i] = new Label("☆");
            stars[i].setStyle("-fx-font-size:34px;-fx-text-fill:#F6A623;-fx-cursor:hand;");
            stars[i].setOnMouseClicked(ev -> {
                selectedRating[0] = idx + 1;
                for (int j = 0; j < 5; j++)
                    stars[j].setText(j <= idx ? "★" : "☆");
                ScaleTransition bounce = new ScaleTransition(Duration.millis(140), stars[idx]);
                bounce.setFromX(1); bounce.setFromY(1);
                bounce.setToX(1.55); bounce.setToY(1.55);
                bounce.setAutoReverse(true); bounce.setCycleCount(2); bounce.play();
            });
            stars[i].setOnMouseEntered(ev -> {
                for (int j = 0; j <= idx; j++) stars[j].setText("★");
                for (int j = idx + 1; j < 5; j++) stars[j].setText("☆");
            });
            stars[i].setOnMouseExited(ev -> {
                for (int j = 0; j < 5; j++)
                    stars[j].setText(j < selectedRating[0] ? "★" : "☆");
            });
            starRow.getChildren().add(stars[i]);
        }
        Label starHint = new Label("Tap a star to rate  ⭐");
        starHint.setStyle("-fx-font-size:11px;-fx-text-fill:#858ea8;-fx-font-style:italic;");

        // Comment textarea
        TextArea reviewText = new TextArea();
        reviewText.setPromptText("Tell us about your stay at Grand Aurelia...  🌸");
        reviewText.setPrefRowCount(4);
        reviewText.setWrapText(true);
        reviewText.setMaxWidth(Double.MAX_VALUE);

        Button submitBtn = actionBtn("💌  Submit Review", "#ff4df0");
        // Cute hover wiggle on submit button
        submitBtn.setOnMouseEntered(e -> {
            TranslateTransition wiggle = new TranslateTransition(Duration.millis(80), submitBtn);
            wiggle.setFromX(0); wiggle.setToX(4);
            wiggle.setCycleCount(4); wiggle.setAutoReverse(true); wiggle.play();
        });

        HBox nameRow = new HBox(12, infoLabel("Name:"), reviewName);
        nameRow.setAlignment(Pos.CENTER_LEFT);
        VBox starBlock = new VBox(4, infoLabel("Rating:"), starRow, starHint);

        reviewFormCard.getChildren().addAll(formTitle, nameRow, starBlock, reviewText, submitBtn);

        // ── Reviews Feed ──────────────────────────────────────────
        Label feedTitle = new Label("💖  Guest Reviews");
        feedTitle.setStyle("-fx-font-size:18px;-fx-font-weight:bold;-fx-text-fill:#ff4df0;-fx-font-family:'Orbitron';");

        VBox reviewsList = new VBox(14);
        reviewsList.setPadding(new Insets(4, 0, 4, 0));
        javafx.scene.control.ScrollPane reviewsScroll = new javafx.scene.control.ScrollPane(reviewsList);
        reviewsScroll.setFitToWidth(true);
        reviewsScroll.setPrefHeight(320);
        reviewsScroll.setStyle("-fx-background-color:transparent;-fx-background:transparent;-fx-border-color:transparent;");

        Runnable refreshFeed = () -> {
            reviewsList.getChildren().clear();
            if (reviews.isEmpty()) {
                Label empty = new Label("No reviews yet — be the first to share!  🌟");
                empty.setStyle("-fx-text-fill:#858ea8;-fx-font-size:13px;-fx-font-style:italic;");
                reviewsList.getChildren().add(empty);
            } else {
                for (Review rev : reviews)
                    reviewsList.getChildren().add(buildReviewCard(rev));
            }
        };
        refreshFeed.run();

        submitBtn.setOnAction(e -> {
            if (reviewName.getText().isBlank()) { showMsg("Oops! 💌", "Please enter your name  🌟"); return; }
            if (selectedRating[0] == 0)          { showMsg("Oops! 💌", "Please pick a star rating  ⭐"); return; }
            if (reviewText.getText().isBlank())  { showMsg("Oops! 💌", "Please write your review  🌸"); return; }

            reviews.add(0, new Review(
                reviewName.getText().trim(), selectedRating[0], reviewText.getText().trim()));

            // reset form
            reviewName.clear();
            reviewText.clear();
            selectedRating[0] = 0;
            for (Label s : stars) s.setText("☆");

            refreshFeed.run();
            toast("Thank you for your review!  💖");

            // animate newest card
            if (!reviewsList.getChildren().isEmpty()) {
                javafx.scene.Node first = reviewsList.getChildren().get(0);
                FadeTransition ft2 = new FadeTransition(Duration.millis(500), first);
                ft2.setFromValue(0); ft2.setToValue(1); ft2.play();
                TranslateTransition tt2 = new TranslateTransition(Duration.millis(500), first);
                tt2.setFromY(-16); tt2.setToY(0);
                tt2.setInterpolator(javafx.animation.Interpolator.EASE_OUT); tt2.play();
            }
        });

        root.getChildren().addAll(pageTitle, hotelCard, reviewFormCard, feedTitle, reviewsScroll);

        javafx.scene.control.ScrollPane outer = new javafx.scene.control.ScrollPane(root);
        outer.setFitToWidth(true);
        outer.setStyle("-fx-background-color:transparent;-fx-background:transparent;-fx-border-color:transparent;");
        return outer;
    }

    private VBox buildReviewCard(Review rev) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(16, 20, 16, 20));
        card.setStyle("-fx-background-color:#181b29;-fx-background-radius:14;"
            + "-fx-border-color:#ff4df033;-fx-border-radius:14;-fx-border-width:1;");

        // Avatar circle with first letter
        Label avatar = new Label(rev.getGuestName().substring(0, 1).toUpperCase());
        avatar.setStyle("-fx-background-color:#ff4df0;-fx-text-fill:white;-fx-font-weight:bold;"
            + "-fx-font-size:15px;-fx-min-width:38;-fx-min-height:38;-fx-alignment:center;"
            + "-fx-background-radius:50;");

        Label name = new Label(rev.getGuestName());
        name.setStyle("-fx-font-weight:bold;-fx-text-fill:#e8eaf0;-fx-font-size:14px;");
        Label date = new Label(rev.getDate());
        date.setStyle("-fx-text-fill:#858ea8;-fx-font-size:11px;");
        VBox nameBox = new VBox(2, name, date);
        HBox.setHgrow(nameBox, Priority.ALWAYS);

        Label starsLbl = new Label(rev.getStars());
        starsLbl.setStyle("-fx-text-fill:#F6A623;-fx-font-size:17px;");

        HBox header = new HBox(12, avatar, nameBox, starsLbl);
        header.setAlignment(Pos.CENTER_LEFT);

        Label comment = new Label(rev.getComment());
        comment.setWrapText(true);
        comment.setStyle("-fx-text-fill:#c0c4d8;-fx-font-size:12px;");

        card.getChildren().addAll(header, comment);

        card.setOnMouseEntered(e -> card.setStyle("-fx-background-color:#1e2133;-fx-background-radius:14;"
            + "-fx-border-color:#ff4df077;-fx-border-radius:14;-fx-border-width:1.5;"
            + "-fx-effect:dropshadow(gaussian,rgba(255,77,240,0.15),12,0,0,3);"));
        card.setOnMouseExited(e -> card.setStyle("-fx-background-color:#181b29;-fx-background-radius:14;"
            + "-fx-border-color:#ff4df033;-fx-border-radius:14;-fx-border-width:1;"));
        return card;
    }

    private Label infoIcon(String emoji) {
        Label l = new Label(emoji);
        l.setStyle("-fx-font-size:22px;");
        l.setMinWidth(38);
        l.setAlignment(Pos.CENTER);
        return l;
    }
    private Label infoLabel(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size:11px;-fx-text-fill:#858ea8;-fx-font-weight:bold;");
        return l;
    }
    private Label infoValue(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size:13px;-fx-text-fill:#e8eaf0;");
        l.setWrapText(true);
        return l;
    }

    // ════════════════════════════════════════════════════════════════
    // UI — SETTINGS
    // ════════════════════════════════════════════════════════════════
    private VBox createSettingsTab() {
        VBox root = new VBox(24);
        root.setPadding(new Insets(36));
        Label title = new Label("Settings & Preferences");
        title.getStyleClass().add("page-title");

        Label themeL = new Label("🎨  Appearance");
        themeL.getStyleClass().add("section-label");
        ToggleButton darkToggle = new ToggleButton(isDark ? "🌙 Dark Mode" : "☀ Light Mode");
        darkToggle.setSelected(isDark);
        darkToggle.getStyleClass().add("theme-toggle");
        darkToggle.setOnAction(e -> {
            isDark = darkToggle.isSelected();
            darkToggle.setText(isDark ? "🌙 Dark Mode" : "☀ Light Mode");
            applyTheme();
            toast("Switched to " + (isDark ? "Dark" : "Light") + " mode");
        });

        Label dataL = new Label("💾  Data Persistence");
        dataL.getStyleClass().add("section-label");
        Label filePathL = new Label("Save file: " + DB.toAbsolutePath());
        filePathL.getStyleClass().add("subtle-label");
        Button saveNow = actionBtn("💾  Save Now", "#38B27A");
        Button resetDb = actionBtn("⚠  Reset All Data", "#E05C5C");
        saveNow.setOnAction(e -> {
            saveToFile();
            toast("Saved ✔");
        });
        resetDb.setOnAction(e -> {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "This will delete ALL rooms and logs.\nAre you sure?", ButtonType.YES, ButtonType.NO);
            confirm.setTitle("Reset Data");
            confirm.setHeaderText(null);
            confirm.showAndWait().ifPresent(bt -> {
                if (bt == ButtonType.YES) {
                    masterData.clear();
                    maintenanceLogs.clear();
                    seedDemoData();
                    saveToFile();
                    updateStats();
                    toast("Data reset to demo defaults.");
                }
            });
        });
        HBox dataRow = new HBox(12, saveNow, resetDb);
        dataRow.setAlignment(Pos.CENTER_LEFT);

        Label hotelL = new Label("🏨  Hotel Information");
        hotelL.getStyleClass().add("section-label");
        GridPane hf = new GridPane();
        hf.setHgap(16);
        hf.setVgap(12);
        TextField hotelName = new TextField("Grand Aurelia Hotel");
        TextField hotelAddr = new TextField("42 Ocean Drive, Udupi, Karnataka");
        TextField hotelPhone = new TextField("+91 820 000 0000");
        TextField hotelEmail = new TextField("info@grandaurelia.com");
        hf.add(lbl("Name"), 0, 0);
        hf.add(hotelName, 1, 0);
        hf.add(lbl("Address"), 0, 1);
        hf.add(hotelAddr, 1, 1);
        hf.add(lbl("Phone"), 0, 2);
        hf.add(hotelPhone, 1, 2);
        hf.add(lbl("Email"), 0, 3);
        hf.add(hotelEmail, 1, 3);
        Button saveHotel = actionBtn("Save Info", "#6C63FF");
        saveHotel.setOnAction(e -> toast("Hotel info saved!"));
        hf.add(saveHotel, 1, 4);

        Label aboutL = new Label("ℹ  About");
        aboutL.getStyleClass().add("section-label");
        Label about = new Label(
                "Grand Aurelia Management Suite  v3.0\nJavaFX · Single-file JSON persistence · hotel_data.json\n© 2025 Grand Aurelia Corp");
        about.getStyleClass().add("subtle-label");

        root.getChildren().addAll(title, themeL, darkToggle, dataL, filePathL, dataRow, hotelL, hf, aboutL, about);
        return root;
    }

    // ════════════════════════════════════════════════════════════════
    // SHARED HELPERS
    // ════════════════════════════════════════════════════════════════
    private void showInvoice(Room r) {
        int nights = Math.max(1, r.getNights());
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle("Invoice — Room " + r.getId());
        a.setHeaderText("Grand Aurelia Hotel");
        a.setContentText("────────────────────────────────\nGuest      : " + r.getGuestName() + "\nEmail      : "
                + r.getGuestEmail() + "\nPhone      : " + r.getGuestPhone() + "\nRoom       : " + r.getId() + " ("
                + r.getType() + ")\nCheck-In   : " + r.getCheckInDate() + "\nCheck-Out  : " + r.getCheckOutDate()
                + "\nNights     : " + nights + "\nRate/Night : Rs." + r.getPrice()
                + "\n────────────────────────────────\nTOTAL DUE  : Rs." + String.format("%.2f", r.getPrice() * nights)
                + "\n────────────────────────────────\nThank you for choosing Grand Aurelia!");
        a.show();
    }

    private void updateStats() {
        statTotal.setText(String.valueOf(masterData.size()));
        statOccupied.setText(String.valueOf(masterData.stream().filter(r -> r.getStatus().equals("Occupied")).count()));
        statAvail.setText(String.valueOf(masterData.stream().filter(r -> r.getStatus().equals("Available")).count()));
        statRevenue.setText("Rs." + String.format("%.0f", masterData.stream()
                .filter(r -> r.getStatus().equals("Occupied")).mapToDouble(Room::getTotalRevenue).sum()));
    }

    private void toast(String msg) {
        Stage t = new Stage();
        t.initStyle(javafx.stage.StageStyle.UNDECORATED);
        Label l = new Label("  " + msg + "  ");
        l.setStyle(
                "-fx-background-color:#1a202c;-fx-text-fill:#e2e8f0;-fx-font-size:13px;-fx-padding:12 20;-fx-background-radius:8;");
        t.setScene(new Scene(new javafx.scene.layout.StackPane(l)));
        t.setAlwaysOnTop(true);
        t.setX(scene.getWindow().getX() + scene.getWidth() - 390);
        t.setY(scene.getWindow().getY() + scene.getHeight() - 90);
        t.show();
        FadeTransition ft = new FadeTransition(Duration.millis(2200), l);
        ft.setFromValue(1);
        ft.setToValue(0);
        ft.setDelay(Duration.millis(1600));
        ft.setOnFinished(e -> t.close());
        ft.play();
    }

    private void fadeIn(javafx.scene.Node node) {
        FadeTransition ft = new FadeTransition(Duration.millis(400), node);
        ft.setFromValue(0);
        ft.setToValue(1);
        ft.play();
    }

    private static Tab tab(String title, javafx.scene.Node content) {
        Tab t = new Tab(title, content);
        t.setClosable(false);
        return t;
    }

    @SuppressWarnings("unchecked")
    private static <R, T> TableColumn<R, T> col(String title, String prop, double width) {
        TableColumn<R, T> c = new TableColumn<>(title);
        c.setCellValueFactory(new PropertyValueFactory<>(prop));
        c.setPrefWidth(width);
        return c;
    }

    private static Label lbl(String t) {
        Label l = new Label(t);
        l.setMinWidth(90);
        l.getStyleClass().add("subtle-label");
        return l;
    }

    private static TextField field(String p) {
        TextField tf = new TextField();
        tf.setPromptText(p);
        tf.setPrefWidth(180);
        return tf;
    }

    @SafeVarargs
    private static <T> ComboBox<T> combo(T... items) {
        ComboBox<T> cb = new ComboBox<>(FXCollections.observableArrayList(items));
        cb.setValue(items[0]);
        cb.setPrefWidth(180);
        return cb;
    }

    private static Button actionBtn(String text, String color) {
        Button b = new Button(text);
        b.setStyle("-fx-background-color:" + color
                + ";-fx-text-fill:white;-fx-font-weight:bold;-fx-background-radius:8;-fx-padding:10 22;-fx-cursor:hand;");
        return b;
    }

    /** Pill-shaped button for the dashboard quick-action bar. */
    private static Button pillBtn(String text, String color) {
        Button b = new Button(text);
        b.setStyle("-fx-background-color:" + color + "22;"
                + "-fx-text-fill:" + color + ";"
                + "-fx-border-color:" + color + "66;"
                + "-fx-border-radius:30;-fx-background-radius:30;"
                + "-fx-padding:8 20;-fx-font-weight:bold;-fx-font-size:12px;-fx-cursor:hand;");
        b.setOnMouseEntered(e -> b.setStyle(
                "-fx-background-color:" + color + ";"
                + "-fx-text-fill:white;"
                + "-fx-border-color:" + color + ";"
                + "-fx-border-radius:30;-fx-background-radius:30;"
                + "-fx-padding:8 20;-fx-font-weight:bold;-fx-font-size:12px;-fx-cursor:hand;"
                + "-fx-effect:dropshadow(gaussian," + color + "88,10,0,0,2);"));
        b.setOnMouseExited(e -> b.setStyle(
                "-fx-background-color:" + color + "22;"
                + "-fx-text-fill:" + color + ";"
                + "-fx-border-color:" + color + "66;"
                + "-fx-border-radius:30;-fx-background-radius:30;"
                + "-fx-padding:8 20;-fx-font-weight:bold;-fx-font-size:12px;-fx-cursor:hand;"));
        return b;
    }

    private void showMsg(String t, String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle(t);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.show();
    }

    // ════════════════════════════════════════════════════════════════
    // THEME
    // ════════════════════════════════════════════════════════════════
    private void applyTheme() {
        scene.getStylesheets().clear();
        String css = buildCss().replace("%23", "#");
        String b64 = java.util.Base64.getEncoder().encodeToString(css.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        scene.getStylesheets().add("data:text/css;base64," + b64);
    }

    private String buildCss() {
        String bg, bg2, card, border, text, textMuted, tabBg, tabSel, tabHover, inputBg, rowOdd;
        if (isDark) {
            bg = "%230f1117";
            bg2 = "%231a1d27";
            card = "%23232736";
            border = "%232d3147";
            text = "%23e8eaf0";
            textMuted = "%23858ea8";
            tabBg = "%230a0c12";
            tabSel = "%231a1d27";
            tabHover = "%23232736";
            inputBg = "%231a1d27";
            rowOdd = "%231e2133";
        } else {
            bg = "%23f0f2f8";
            bg2 = "%23ffffff";
            card = "%23ffffff";
            border = "%23dde1ed";
            text = "%231a1d27";
            textMuted = "%23707897";
            tabBg = "%232d3748";
            tabSel = "%23404d63";
            tabHover = "%23364154";
            inputBg = "%23ffffff";
            rowOdd = "%23f7f9ff";
        }
        return ".root{-fx-background-color:" + bg + ";-fx-font-family:'Orbitron';}" +
                ".tab-pane>.tab-header-area>.tab-header-background{-fx-background-color:" + tabBg + ";}" +
                ".tab{-fx-background-color:transparent;-fx-padding:14 36;-fx-cursor:hand;}" +
                ".tab:hover{-fx-background-color:" + tabHover + ";}" +
                ".tab:selected{-fx-background-color:" + tabSel
                + ";-fx-border-color:%23ff4df0;-fx-border-width:0 0 3 0;}" +
                ".tab>.tab-container>.tab-label{-fx-text-fill:%23e2e8f0;-fx-font-size:13px;-fx-font-weight:bold;}" +
                ".page-title{-fx-font-size:28px;-fx-font-weight:bold;-fx-text-fill:" + text + ";-fx-padding:0 0 8 0;}" +
                ".section-label{-fx-font-size:15px;-fx-font-weight:bold;-fx-text-fill:" + text
                + ";-fx-padding:8 0 2 0;}" +
                ".subtle-label{-fx-font-size:13px;-fx-text-fill:" + textMuted + ";}" +
                ".stat-card{-fx-background-color:" + card
                + ";-fx-background-radius:12;-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.18),16,0,0,4);-fx-padding:20 24;}"
                +
                ".stat-label{-fx-font-size:12px;-fx-text-fill:" + textMuted + ";-fx-font-family:'Orbitron';}" +
                ".stat-value{-fx-font-size:32px;-fx-font-weight:bold;-fx-font-family:'Orbitron';}" +
                ".button{-fx-background-color:%23ff4df0;-fx-text-fill:white;-fx-font-weight:bold;-fx-background-radius:8;-fx-padding:10 22;-fx-cursor:hand;-fx-effect:dropshadow(gaussian,rgba(108,99,255,0.35),8,0,0,3);}"
                +
                ".button:hover{-fx-background-color:%239333ea;}" +
                ".btn-ghost{-fx-background-color:transparent;-fx-text-fill:" + text + ";-fx-border-color:" + border
                + ";-fx-border-radius:8;-fx-background-radius:8;-fx-padding:10 22;-fx-cursor:hand;}" +
                ".btn-ghost:hover{-fx-background-color:" + card + ";}" +
                ".btn-danger-sm{-fx-background-color:%23E05C5C;-fx-text-fill:white;-fx-background-radius:6;-fx-padding:5 12;-fx-font-size:12px;-fx-cursor:hand;}"
                +
                ".btn-success-sm{-fx-background-color:%2338B27A;-fx-text-fill:white;-fx-background-radius:6;-fx-padding:5 12;-fx-font-size:12px;-fx-cursor:hand;}"
                +
                ".theme-toggle{-fx-background-color:%23ff4df0;-fx-text-fill:white;-fx-font-weight:bold;-fx-background-radius:20;-fx-padding:10 28;-fx-cursor:hand;}"
                +
                ".glass-table{-fx-background-color:" + card + ";-fx-background-radius:12;-fx-border-color:" + border
                + ";-fx-border-radius:12;-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.1),12,0,0,2);}" +
                ".glass-table .column-header{-fx-background-color:" + bg2
                + ";-fx-border-width:0 0 2 0;-fx-border-color:" + border + ";-fx-padding:10;}" +
                ".glass-table .column-header-background{-fx-background-color:" + bg2 + ";}" +
                ".glass-table .column-header .label{-fx-text-fill:" + text
                + ";-fx-font-size:12px;-fx-font-weight:bold;-fx-font-family:Georgia,serif;}" +
                ".glass-table .table-row-cell{-fx-background-color:" + card
                + ";-fx-border-color:transparent;-fx-cell-size:40px;}" +
                ".glass-table .table-row-cell:odd{-fx-background-color:" + rowOdd + ";}" +
                ".glass-table .table-row-cell:hover{-fx-background-color:" + (isDark ? "%232a2e44" : "%23eef0ff") + ";}"
                +
                ".glass-table .table-row-cell .text{-fx-fill:" + text + ";}" +
                ".glass-table .table-row-cell:selected{-fx-background-color:%23ff4df022;}" +
                ".row-occupied{-fx-background-color:" + (isDark ? "%23301e1e" : "%23fff5f5") + " !important;}" +
                ".row-maintenance{-fx-background-color:" + (isDark ? "%23332800" : "%23fffbea") + " !important;}" +
                ".status-badge{-fx-background-radius:20;-fx-padding:4 12;-fx-font-size:11px;-fx-font-weight:bold;}" +
                ".badge-available{-fx-background-color:%2338B27A22;-fx-text-fill:%2338B27A;-fx-border-color:%2338B27A40;-fx-border-radius:20;}"
                +
                ".badge-occupied{-fx-background-color:%23E05C5C22;-fx-text-fill:%23E05C5C;-fx-border-color:%23E05C5C40;-fx-border-radius:20;}"
                +
                ".badge-maintenance{-fx-background-color:%23F6A62322;-fx-text-fill:%23F6A623;-fx-border-color:%23F6A62340;-fx-border-radius:20;}"
                +
                ".text-field,.combo-box,.date-picker,.text-area{-fx-background-color:" + inputBg + ";-fx-border-color:"
                + border + ";-fx-border-radius:8;-fx-background-radius:8;-fx-padding:8 12;-fx-text-fill:" + text
                + ";-fx-font-family:'Orbitron';}" +
                ".text-area .content{-fx-background-color:" + inputBg + ";-fx-text-fill:" + text + ";}" +
                ".text-field:focused,.combo-box:focused,.date-picker:focused,.text-area:focused{-fx-border-color:%23ff4df0;-fx-effect:dropshadow(gaussian,rgba(108,99,255,0.25),6,0,0,0);}"
                +
                ".label{-fx-text-fill:" + text + ";-fx-font-family:'Orbitron';}" +
                ".titled-pane>.title{-fx-background-color:" + card + ";-fx-border-color:" + border
                + ";-fx-border-radius:10;-fx-background-radius:10;-fx-padding:10 16;}" +
                ".titled-pane>.title>.text{-fx-fill:" + text + ";-fx-font-weight:bold;-fx-font-size:14px;}" +
                ".titled-pane>.content{-fx-background-color:" + card + ";-fx-border-color:" + border
                + ";-fx-border-radius:0 0 10 10;}" +
                ".form-card{-fx-background-color:" + card + ";-fx-background-radius:12;-fx-border-color:" + border
                + ";-fx-border-radius:12;-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.10),10,0,0,2);}" +
                ".modern-check{-fx-text-fill:" + text + ";-fx-font-size:13px;}" +
                ".scroll-bar:horizontal .thumb,.scroll-bar:vertical .thumb{-fx-background-color:%23ff4df066;-fx-background-radius:4;}"
                +
                ".scroll-bar{-fx-background-color:" + bg2 + ";}";
    }

    public static void main(String[] args) {
        launch(args);
    }
}