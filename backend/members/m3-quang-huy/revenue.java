package stockflow.members.m3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import stockflow.shared.product;
import stockflow.shared.transaction;
import stockflow.shared.transaction_status;
import stockflow.shared.transaction_type;

public class revenue {

    public static final class BucketAccumulator {
        final String period;
        long revenue;
        long inboundCostEstimate;
        long totalInQuantity;
        long totalOutQuantity;
        int outTransactions;
        int inTransactions;
        int undoneTransactions;

        BucketAccumulator(String period) {
            this.period = period;
        }

        Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("period", period);
            map.put("revenue", revenue);
            map.put("totalInQuantity", totalInQuantity);
            map.put("totalOutQuantity", totalOutQuantity);
            map.put("inTransactions", inTransactions);
            map.put("outTransactions", outTransactions);
            map.put("totalTransactions", inTransactions + outTransactions);
            map.put("undoneTransactions", undoneTransactions);
            return map;
        }
    }

    public Map<String, Object> buildSummary(List<transaction> transactions, List<product> products) {
        long totalRevenue = 0L;
        long totalInQty = 0L;
        long totalOutQty = 0L;
        int activeCount = 0;
        int undoneCount = 0;
        int activeInCount = 0;
        int activeOutCount = 0;

        for (transaction tx : transactions) {
            if (tx.getStatus() == transaction_status.UNDONE) {
                undoneCount++;
                continue;
            }
            activeCount++;
            if (tx.getType() == transaction_type.OUT) {
                totalRevenue = Math.addExact(totalRevenue, tx.getTotalAmount());
                totalOutQty += tx.getQuantity();
                activeOutCount++;
            } else {
                totalInQty += tx.getQuantity();
                activeInCount++;
            }
        }

        long totalInventoryValue = 0L;
        for (product p : products) {
            totalInventoryValue = Math.addExact(totalInventoryValue, p.getInventoryValue());
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalRevenue", totalRevenue);
        summary.put("totalInQuantity", totalInQty);
        summary.put("totalOutQuantity", totalOutQty);
        summary.put("totalTransactions", transactions.size());
        summary.put("activeTransactions", activeCount);
        summary.put("activeInTransactions", activeInCount);
        summary.put("activeOutTransactions", activeOutCount);
        summary.put("undoneTransactions", undoneCount);
        summary.put("totalInventoryValue", totalInventoryValue);
        summary.put(
                "note",
                "Doanh thu được tính từ giao dịch XUẤT (OUT) ở trạng thái ACTIVE theo đơn giá tại thời điểm giao dịch; không phải lợi nhuận ròng.");
        return summary;
    }

    public Map<String, Object> buildDailyReport(List<transaction> transactions, List<product> products) { return buildGroupedReport(transactions, products, 10, "daily"); }
    public Map<String, Object> buildMonthlyReport(List<transaction> transactions, List<product> products) { return buildGroupedReport(transactions, products, 7, "monthly"); }

    private Map<String, Object> buildGroupedReport(
            List<transaction> transactions, List<product> products, int prefixLen, String granularity) {
        List<BucketAccumulator> buckets = new ArrayList<>();
        for (transaction tx : transactions) {
            String created = tx.getCreatedAt();
            String period = created != null && created.length() >= prefixLen
                    ? created.substring(0, prefixLen)
                    : "unknown";
            BucketAccumulator bucket = findOrCreate(buckets, period);
            if (tx.getStatus() == transaction_status.UNDONE) {
                bucket.undoneTransactions++;
                continue;
            }
            if (tx.getType() == transaction_type.OUT) {
                bucket.revenue = Math.addExact(bucket.revenue, tx.getTotalAmount());
                bucket.totalOutQuantity += tx.getQuantity();
                bucket.outTransactions++;
            } else {
                bucket.inboundCostEstimate += tx.getTotalAmount();
                bucket.totalInQuantity += tx.getQuantity();
                bucket.inTransactions++;
            }
        }

        buckets.sort(Comparator.comparing(b -> b.period));
        List<Map<String, Object>> series = new ArrayList<>(buckets.size());
        for (BucketAccumulator b : buckets) {
            series.add(b.toMap());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("granularity", granularity);
        result.put("summary", buildSummary(transactions, products));
        result.put("series", series);
        return result;
    }

    private BucketAccumulator findOrCreate(List<BucketAccumulator> buckets, String period) {
        for (BucketAccumulator b : buckets) {
            if (b.period.equals(period)) {
                return b;
            }
        }
        BucketAccumulator created = new BucketAccumulator(period);
        buckets.add(created);
        return created;
    }
}
