package bigdata.matmul.benchmark;

/**
 * Labels shared by every row of one program run.
 *
 * @param environment free label of the execution environment, e.g. {@code local-1machine} or {@code lan-3machines}
 * @param launch      number of the launch (independent repetition of the whole configuration) set by the scripts
 * @param seed        seed of matrix A; B uses {@code seed + 1}
 */
public record RunContext(String environment, int launch, long seed) {
}
