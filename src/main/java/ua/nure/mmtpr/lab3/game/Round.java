package ua.nure.mmtpr.lab3.game;

public record Round(int number, int strategyA, int strategyB, int payoffA, int totalA, int trust) {

    public int payoffB() {
        return -payoffA;
    }
}
