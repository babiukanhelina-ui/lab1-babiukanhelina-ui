package ua.restaurant.io;

import java.util.List;

public record LoadResult(int readCount, int addedCount, List<RejectedRecord> rejected) {
    public LoadResult { rejected = List.copyOf(rejected); }
}
