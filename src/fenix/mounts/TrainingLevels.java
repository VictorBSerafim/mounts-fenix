package fenix.mounts;

/** Points needed for each level. Only the total is stored, so new costs in config.yml apply to animals already trained. */
record TrainingLevels(int max, int firstCost, int costGrowth) {
    record Progress(int level, long points, long needed) {}

    long costAfter(int level) {
        return firstCost + (long) level * costGrowth;
    }

    Progress of(long total) {
        int level = 0;
        long left = total;
        while (level < max && left >= costAfter(level)) {
            left -= costAfter(level);
            level++;
        }
        return level == max ? new Progress(max, 0, 0) : new Progress(level, left, costAfter(level));
    }
}
