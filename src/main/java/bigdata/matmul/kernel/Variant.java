package bigdata.matmul.kernel;

public enum Variant {
    BASIC("ijk_basic"),
    SEQUENTIAL("ikj_sequential"),
    PARALLEL("ikj_parallel");

    private final String methodName;

    Variant(String methodName) {
        this.methodName = methodName;
    }

    public String methodName() {
        return methodName;
    }

    public static Variant fromText(String text) {
        for (Variant variant : values()) {
            if (variant.name().equalsIgnoreCase(text) || variant.methodName.equalsIgnoreCase(text)) {
                return variant;
            }
        }
        throw new IllegalArgumentException("Unknown variant: " + text);
    }
}
