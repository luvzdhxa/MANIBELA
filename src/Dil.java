

// ---------------------------------------------------------------- HOME (after the shift)
class Dil {
    String q, a, b;
    int costA, costB, beaA, misA, beaB, misB, debtA, debtB;
    boolean needDebt;
    Dil(String q, String a, int costA, int beaA, int misA, int debtA, String b, int costB, int beaB, int misB, int debtB, boolean needDebt) {
        this.q = q; this.a = a; this.costA = costA; this.beaA = beaA; this.misA = misA; this.debtA = debtA;
        this.b = b; this.costB = costB; this.beaB = beaB; this.misB = misB; this.debtB = debtB; this.needDebt = needDebt;
    }
}
