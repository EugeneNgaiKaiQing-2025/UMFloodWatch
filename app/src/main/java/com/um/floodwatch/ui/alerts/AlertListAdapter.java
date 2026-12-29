package com.um.floodwatch.ui.alerts;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;
import com.um.floodwatch.R;
import com.um.floodwatch.databinding.ItemAlertBinding;
import com.um.floodwatch.ui.report.CommunityReportLabels;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class AlertListAdapter extends RecyclerView.Adapter<AlertListAdapter.Holder> {
    public interface Click { void onClick(AlertListItem item); }
    private final Click click;
    private final List<AlertListItem> items = new ArrayList<>();
    private final Set<String> readIds = new HashSet<>();
    private final Map<String, String> zoneNames = new HashMap<>();

    public AlertListAdapter(Click click) { this.click = click; }

    public void submit(List<AlertListItem> values, Set<String> read, Map<String, String> names) {
        List<AlertListItem> oldItems = new ArrayList<>(items);
        Set<String> oldRead = new HashSet<>(readIds);
        Map<String, String> oldNames = new HashMap<>(zoneNames);
        List<AlertListItem> nextItems = new ArrayList<>(values);
        Set<String> nextRead = new HashSet<>(read);
        Map<String, String> nextNames = new HashMap<>(names);
        DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override public int getOldListSize() { return oldItems.size(); }
            @Override public int getNewListSize() { return nextItems.size(); }
            @Override public boolean areItemsTheSame(int oldPosition, int newPosition) {
                return oldItems.get(oldPosition).id.equals(nextItems.get(newPosition).id);
            }
            @Override public boolean areContentsTheSame(int oldPosition, int newPosition) {
                AlertListItem oldItem = oldItems.get(oldPosition);
                AlertListItem newItem = nextItems.get(newPosition);
                return Objects.equals(oldItem.title, newItem.title) && Objects.equals(oldItem.message, newItem.message)
                    && Objects.equals(oldItem.zoneId, newItem.zoneId) && Objects.equals(oldItem.severity, newItem.severity)
                    && Objects.equals(oldItem.createdAt, newItem.createdAt) && Objects.equals(oldItem.expiresAt, newItem.expiresAt)
                    && Objects.equals(oldItem.sourceType, newItem.sourceType)
                    && Objects.equals(oldItem.communityStatus, newItem.communityStatus)
                    && oldItem.syntheticDemo == newItem.syntheticDemo
                    && Objects.equals(oldItem.syntheticLabel, newItem.syntheticLabel)
                    && oldRead.contains(oldItem.id) == nextRead.contains(newItem.id)
                    && Objects.equals(zoneNamesFor(oldItem, oldNames), zoneNamesFor(newItem, nextNames));
            }
        });
        items.clear(); items.addAll(nextItems);
        readIds.clear(); readIds.addAll(nextRead);
        zoneNames.clear(); zoneNames.putAll(nextNames);
        diff.dispatchUpdatesTo(this);
    }

    private String zoneNamesFor(AlertListItem item, Map<String, String> names) {
        return names.getOrDefault(item.zoneId, item.zoneId == null ? "Campus-wide" : item.zoneId);
    }

    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Holder(ItemAlertBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        AlertListItem item = items.get(position);
        boolean read = readIds.contains(item.id);
        String zone = zoneNamesFor(item, zoneNames);
        String severity = item.severity == null ? holder.binding.getRoot().getContext().getString(R.string.status_unknown) : item.severity;
        String timestamp = item.createdAt == null ? holder.binding.getRoot().getContext().getString(R.string.report_time_unavailable)
            : android.text.format.DateUtils.getRelativeTimeSpanString(item.createdAt.toDate().getTime()).toString();
        String title = item.title == null || item.title.trim().isEmpty()
            ? holder.binding.getRoot().getContext().getString(R.string.alert_default_title) : item.title;
        if (item.syntheticDemo) title = item.syntheticLabel == null || item.syntheticLabel.trim().isEmpty()
            ? holder.binding.getRoot().getContext().getString(R.string.alert_synthetic_demo_title) : item.syntheticLabel;
        holder.binding.alertTitle.setText(title);
        android.content.Context context = holder.binding.getRoot().getContext();
        String metadata = context.getString(R.string.alert_metadata_format, zone, severity, timestamp,
            context.getString(read ? R.string.alert_read : R.string.alert_new));
        String source = "COMMUNITY_ADVISORY".equals(item.sourceType)
            ? context.getString(R.string.alert_source_community_advisory)
            : item.sourceType == null ? context.getString(R.string.alert_source_unavailable) : item.sourceType;
        metadata = item.communityStatus == null
            ? context.getString(R.string.alert_metadata_source_format, metadata, source)
            : context.getString(R.string.alert_metadata_source_community_status_format,
                metadata, source, CommunityReportLabels.community(item.communityStatus));
        holder.binding.alertMeta.setText(metadata);
        holder.binding.alertMessage.setText(item.message == null ? holder.binding.getRoot().getContext().getString(R.string.alert_details_unavailable) : item.message);
        holder.binding.getRoot().setAlpha(read ? 0.82f : 1f);
        holder.binding.alertDetails.setOnClickListener(v -> click.onClick(item));
        holder.binding.getRoot().setOnClickListener(v -> click.onClick(item));
    }

    @Override public int getItemCount() { return items.size(); }

    static final class Holder extends RecyclerView.ViewHolder {
        final ItemAlertBinding binding;
        Holder(ItemAlertBinding binding) { super(binding.getRoot()); this.binding = binding; }
    }
}
