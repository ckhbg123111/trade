package main.java.app.core;

public enum AppMode {
    LIVE,
    PAPER,
    BACKTEST;

    public static AppMode fromString(String s) {
        if (s == null) return PAPER;
        switch (s.toLowerCase()) {
            case "live":
                return LIVE;
            case "paper":
                return PAPER;
            case "backtest":
                return BACKTEST;
            default:
                return PAPER;
        }
    }
}


