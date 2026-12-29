package com.um.floodwatch.ui.report;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;
import com.um.floodwatch.R;
import com.um.floodwatch.databinding.ItemReportBinding;
import com.um.floodwatch.ui.report.CommunityReportLabels;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class ReportFeedAdapter extends RecyclerView.Adapter<ReportFeedAdapter.Holder> {
    public interface Actions {
        void onDetails(ReportListItem item);
        void onVote(ReportListItem item, String voteType);
    }
    private final Actions actions;
    private final List<ReportListItem> items = new ArrayList<>();
    private boolean votingAllowed;
    private String uid;

    public ReportFeedAdapter(Actions actions) { this.actions = actions; }

    public void submit(List<ReportListItem> next, String currentUid, boolean canVote) {
        List<ReportListItem> oldItems = new ArrayList<>(items);
        String oldUid = uid;
        boolean oldCanVote = votingAllowed;
        List<ReportListItem> nextItems = new ArrayList<>(next);
        DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override public int getOldListSize() { return oldItems.size(); }
            @Override public int getNewListSize() { return nextItems.size(); }
            @Override public boolean areItemsTheSame(int oldPosition, int newPosition) {
                return oldItems.get(oldPosition).id.equals(nextItems.get(newPosition).id);
            }
            @Override public boolean areContentsTheSame(int oldPosition, int newPosition) {
                ReportListItem oldItem = oldItems.get(oldPosition);
                ReportListItem newItem = nextItems.get(newPosition);
                return Objects.equals(oldItem.zoneId, newItem.zoneId) && Objects.equals(oldItem.zoneName, newItem.zoneName)
                    && Objects.equals(oldItem.incidentType, newItem.incidentType) && Objects.equals(oldItem.severity, newItem.severity)
                    && Objects.equals(oldItem.status, newItem.status) && Objects.equals(oldItem.verificationStatus, newItem.verificationStatus)
                    && Objects.equals(oldItem.createdAt, newItem.createdAt) && Objects.equals(oldItem.description, newItem.description)
                    && oldItem.confirmCount == newItem.confirmCount && oldItem.clearedCount == newItem.clearedCount
                    && oldItem.voteTotalsAvailable == newItem.voteTotalsAvailable
                    && Objects.equals(oldItem.communityStatus, newItem.communityStatus)
                    && oldItem.syntheticDemo == newItem.syntheticDemo
                    && Objects.equals(oldItem.syntheticLabel, newItem.syntheticLabel)
                    && Objects.equals(oldItem.aiAssessmentStatus, newItem.aiAssessmentStatus)
                    && Objects.equals(oldItem.aiModelLabel, newItem.aiModelLabel)
                    && Objects.equals(oldItem.aiConfidence, newItem.aiConfidence)
                    && Objects.equals(oldItem.aiSummary, newItem.aiSummary)
                    && oldItem.publicProjection == newItem.publicProjection && Objects.equals(oldUid, currentUid) && oldCanVote == canVote;
            }
        });
        items.clear(); items.addAll(nextItems);
        uid = currentUid;
        votingAllowed = canVote;
        diff.dispatchUpdatesTo(this);
    }

    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemReportBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        ReportListItem item = items.get(position);
        holder.binding.reportTitle.setText(holder.binding.getRoot().getContext().getString(R.string.report_title_format,
            item.zoneName, item.incidentType.replace('_', ' ')));
        String time = item.createdAt == null ? holder.binding.getRoot().getContext().getString(R.string.report_time_unavailable)
            : android.text.format.DateUtils.getRelativeTimeSpanString(item.createdAt.toDate().getTime(),
                System.currentTimeMillis(), android.text.format.DateUtils.MINUTE_IN_MILLIS).toString();
        holder.binding.reportMetadata.setText(holder.binding.getRoot().getContext().getString(
            R.string.report_status_format, item.severity, item.status, time));
        String verification = item.verificationStatus == null || item.verificationStatus.isEmpty()
            ? holder.binding.getRoot().getContext().getString(R.string.report_assessment_not_public)
            : holder.binding.getRoot().getContext().getString(R.string.report_assessment_format, item.verificationStatus);
        StringBuilder status = new StringBuilder();
        if (item.syntheticDemo) status.append(item.syntheticLabel == null
            ? "TEST ONLY – Simulated incident" : item.syntheticLabel).append(" · ");
        if (item.publicProjection) {
            status.append(CommunityReportLabels.combined(item.aiAssessmentStatus, item.communityStatus));
        } else status.append(CommunityReportLabels.assessment(item.verificationStatus));
        holder.binding.reportStatus.setText(status.toString());
        boolean active = "ACTIVE".equals(item.status);
        holder.binding.voteSummary.setVisibility(item.publicProjection ? android.view.View.VISIBLE : android.view.View.GONE);
        if (item.publicProjection) holder.binding.voteSummary.setText(holder.binding.getRoot().getContext().getString(
            R.string.report_vote_summary_format, item.confirmCount, item.clearedCount));
        holder.binding.voteActions.setVisibility(item.publicProjection && votingAllowed && active ? android.view.View.VISIBLE : android.view.View.GONE);
        holder.binding.confirmButton.setText(R.string.report_confirm_vote);
        holder.binding.clearedButton.setText(R.string.report_cleared_vote);
        holder.binding.confirmButton.setOnClickListener(v -> actions.onVote(item, "CONFIRM"));
        holder.binding.clearedButton.setOnClickListener(v -> actions.onVote(item, "CLEARED"));
        holder.binding.detailsButton.setOnClickListener(v -> actions.onDetails(item));
        holder.binding.getRoot().setOnClickListener(v -> actions.onDetails(item));
    }

    @Override public int getItemCount() { return items.size(); }
    static final class Holder extends RecyclerView.ViewHolder {
        final ItemReportBinding binding;
        Holder(ItemReportBinding binding) { super(binding.getRoot()); this.binding = binding; }
    }
}
