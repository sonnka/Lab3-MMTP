package ua.nure.mmtpr.lab3.model;

public record Strategy(String code, String name, String shortName, String description) {

    public String label() {
        return code + " — " + name;
    }
}
