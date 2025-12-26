package view;

import model.TrafficEntry;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/**
 * Table model for displaying traffic entries.
 */
public class TrafficTableModel extends AbstractTableModel {
    private static final String[] COLUMNS = {
            "Proxy Host", "Method", "URL", "Resp Status", "Resp Length",
            "Equal Status", "Equal Length", "Time (ms)"
    };

    private final List<TrafficEntry> entries = new ArrayList<>();

    @Override
    public int getRowCount() {
        return entries.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        if (rowIndex < 0 || rowIndex >= entries.size()) return null;
        TrafficEntry entry = entries.get(rowIndex);
        
        return switch (columnIndex) {
            case 0 -> entry.getProxyHost();
            case 1 -> entry.getMethod();
            case 2 -> truncateUrl(entry.getUrl());
            case 3 -> formatStatus(entry);
            case 4 -> formatLength(entry);
            case 5 -> entry.isSuccess() ? (entry.isStatusEqual() ? "✓" : "✗") : "-";
            case 6 -> entry.isSuccess() ? (entry.isLengthEqual() ? "✓" : "✗") : "-";
            case 7 -> entry.getRequestTime();
            default -> null;
        };
    }

    private String truncateUrl(String url) {
        if (url == null) return "";
        return url.length() > 80 ? url.substring(0, 80) + "..." : url;
    }

    private String formatStatus(TrafficEntry entry) {
        if (!entry.isSuccess()) {
            return entry.getOriginalStatus() + " → ERR";
        }
        return entry.getOriginalStatus() + " → " + entry.getMirrorStatus();
    }

    private String formatLength(TrafficEntry entry) {
        if (!entry.isSuccess()) {
            return entry.getOriginalLength() + " → ERR";
        }
        return entry.getOriginalLength() + " → " + entry.getMirrorLength();
    }

    public void addEntry(TrafficEntry entry) {
        int index = entries.size();
        entries.add(entry);
        fireTableRowsInserted(index, index);
    }

    public void clear() {
        int size = entries.size();
        if (size > 0) {
            entries.clear();
            fireTableRowsDeleted(0, size - 1);
        }
    }

    public TrafficEntry getEntry(int rowIndex) {
        if (rowIndex >= 0 && rowIndex < entries.size()) {
            return entries.get(rowIndex);
        }
        return null;
    }
}

