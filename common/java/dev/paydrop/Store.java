package dev.paydrop;

import com.google.gson.GsonBuilder;
import java.nio.file.*;
import java.util.*;

public final class Store {
    public static final class Data {
        public Map<String, Double> totals = new HashMap<>();
        public double biggest = 0;
        public String biggestBy = "-";
        public double goal = 0;
        public double goalProgress = 0;
        public double min = 0;
        public boolean muted = false;
        public String regex = Payments.DEFAULT_REGEX;
    }

    private final Path file;
    public Data data = new Data();
    public double session = 0;

    public Store(Path file) {
        this.file = file;
        try {
            if (Files.exists(file)) data = new GsonBuilder().create().fromJson(Files.readString(file), Data.class);
        } catch (Exception e) {
            // keep a copy of an unreadable file instead of silently overwriting it
            try { Files.copy(file, file.resolveSibling("paydrop.broken.json"), StandardCopyOption.REPLACE_EXISTING); } catch (Exception ignored) {}
        }
        if (data == null) data = new Data();
    }

    public void add(Payments.Payment p) {
        data.totals.merge(p.name(), p.amount(), Double::sum);
        session += p.amount();
        if (data.goal > 0) data.goalProgress += p.amount();
        if (p.amount() > data.biggest) { data.biggest = p.amount(); data.biggestBy = p.name(); }
        save();
    }

    public List<Map.Entry<String, Double>> top() {
        return data.totals.entrySet().stream()
            .sorted(Map.Entry.<String, Double>comparingByValue().reversed()).limit(10).toList();
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(data));
        } catch (Exception e) { e.printStackTrace(); }
    }
}
