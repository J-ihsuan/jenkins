package hudson.views;

import hudson.Extension;
import hudson.model.Job;
import hudson.model.Run;
import org.kohsuke.stapler.DataBoundConstructor;

public class DurationTrendColumn extends ListViewColumn {

    private static final double SIMILAR_THRESHOLD_PERCENT = 10.0;

    @DataBoundConstructor
    public DurationTrendColumn() {}

    /** Main text shown in column **/
    public String getMainText(Job<?, ?> job) {
        Double pct = pctVsPrevious(job);
        if (pct == null) return "–";
        if (Math.abs(pct) <= SIMILAR_THRESHOLD_PERCENT) {
            return String.format("≈ %+.1f%%", pct);
        }
        String arrow = pct < 0 ? "▼" : "▲";
        return String.format("%s %+.1f%%", arrow, pct);
    }

    /** Three-color stock-style: green(-) / grey / yellow(+) **/
    public String getMainColor(Job<?, ?> job) {
        Double pct = pctVsPrevious(job);
        if (pct == null) return "#888";
        if (pct < -SIMILAR_THRESHOLD_PERCENT) return "#0a0";
        if (pct >  SIMILAR_THRESHOLD_PERCENT) return "#d90";
        return "#888";
    }

    /** Multi-line plain-text tooltip **/
    public String getDescription(Job<?, ?> job) {
        Run<?, ?> last = job.getLastBuild();
        if (last == null) return "Build duration trend: no builds yet.";

        StringBuilder sb = new StringBuilder();
        sb.append("Build Duration Trend\n");
        sb.append("Current (#").append(last.getNumber())
                .append("): ").append(formatMs(last.getDuration())).append("\n\n");

        sb.append("Previous build: ").append(formatLine(pctVsPrevious(job))).append("\n");
        sb.append("Avg. of previous 5 builds: ").append(formatLine(pctVsAverage(job, 5))).append("\n\n");

        sb.append("Recent builds:\n");
        Run<?, ?> b = last.getPreviousBuild();
        int count = 0;
        while (b != null && count < 5) {
            sb.append("  (#").append(b.getNumber()).append(")")
                    .append("  ").append(formatMs(b.getDuration())).append("\n");
            b = b.getPreviousBuild();
            count++;
        }
        return sb.toString();
    }

    private String formatLine(Double pct) {
        if (pct == null) return "n/a";
        if (Math.abs(pct) <= SIMILAR_THRESHOLD_PERCENT) return String.format("≈ Similar (%+.1f%%)", pct);
        String arrow = pct < 0 ? "▼" : "▲";
        String desc  = pct < 0 ? "Faster" : "Slower";
        return String.format("%s %s (%+.1f%%)", arrow, desc, pct);
    }

    /** Format milliseconds e.g. "13.45 sec" or "1 min 23 sec" **/
    private String formatMs(long ms) {
        if (ms <= 0) return "n/a";
        if (ms < 60_000) {
            return String.format("%.2f sec", ms / 1000.0);
        }
        long minutes = ms / 60_000;
        long seconds = (ms % 60_000) / 1000;
        return String.format("%d min %d sec", minutes, seconds);
    }

    private Double pctVsPrevious(Job<?, ?> job) {
        Run<?, ?> last = job.getLastBuild();
        if (last == null || last.getDuration() <= 0) return null;
        Run<?, ?> prev = last.getPreviousBuild();
        if (prev == null || prev.getDuration() <= 0) return null;
        return (last.getDuration() - prev.getDuration()) * 100.0 / prev.getDuration();
    }

    private Double pctVsAverage(Job<?, ?> job, int n) {
        Run<?, ?> last = job.getLastBuild();
        if (last == null || last.getDuration() <= 0) return null;

        long sum = 0;
        int count = 0;

        Run<?, ?> b = last.getPreviousBuild();
        while (b != null && count < n) {
            if (b.getDuration() > 0) {
                sum += b.getDuration();
                count++;
            }
            b = b.getPreviousBuild();
        }
        if (count == 0) return null;
        double avg = (double) sum / count;

        return (last.getDuration() - avg) * 100.0 / avg;
    }

    @Extension
    public static class DescriptorImpl extends ListViewColumnDescriptor {

        @Override
        public String getDisplayName() {
            return "Duration Trend";
        }

        @Override
        public boolean shownByDefault() {
            return false;
        }
    }
}
