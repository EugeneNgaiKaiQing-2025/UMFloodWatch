package com.um.floodwatch.ui.review;

import android.os.Bundle;
import android.text.InputFilter;
import android.view.View;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.um.floodwatch.R;
import com.um.floodwatch.databinding.ActivityReviewerBinding;
import com.um.floodwatch.ui.report.LocalBackendClient;
import java.net.URI;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class ReviewerActivity extends AppCompatActivity {
    private final ReviewerRepository repository = new ReviewerRepository();
    private final List<DocumentSnapshot> reports = new ArrayList<>();
    private ActivityReviewerBinding binding;
    private ArrayAdapter<String> adapter;
    private FirebaseUser reviewer;
    private DocumentSnapshot cursor;
    private DocumentSnapshot selected;
    private boolean loading;
    private boolean writing;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        binding = ActivityReviewerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1);
        binding.pending.setAdapter(adapter);
        binding.pending.setOnItemClickListener((parent, view, position, id) -> showReport(reports.get(position)));
        binding.refresh.setOnClickListener(v -> load(false));
        binding.more.setOnClickListener(v -> load(true));
        binding.back.setOnClickListener(v -> leave());
        binding.approve.setOnClickListener(v -> confirm(true));
        binding.reject.setOnClickListener(v -> confirm(false));
        binding.managePublished.setOnClickListener(v -> managePublished());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { leave(); }
        });
        reviewer = FirebaseAuth.getInstance().getCurrentUser();
        if (reviewer == null || reviewer.isAnonymous() || !reviewer.isEmailVerified()) {
            binding.status.setText(R.string.review_denied);
            return;
        }
        binding.status.setText(R.string.review_loading);
        repository.isReviewer(reviewer.getUid()).addOnCompleteListener(task -> {
            if (!active()) return;
            if (!task.isSuccessful() || !Boolean.TRUE.equals(task.getResult())) {
                binding.status.setText(R.string.review_denied);
                return;
            }
            showQueue();
            load(false);
        });
    }

    private boolean active() {
        FirebaseUser current = FirebaseAuth.getInstance().getCurrentUser();
        return !isDestroyed() && !isFinishing() && reviewer != null
            && current != null && reviewer.getUid().equals(current.getUid());
    }

    private void managePublished() {
        if (!active() || writing) return;
        binding.managePublished.setEnabled(false);
        repository.published().addOnCompleteListener(task -> {
            if (!active()) return;
            binding.managePublished.setEnabled(true);
            if (!task.isSuccessful()) {
                binding.status.setText(R.string.review_read_error);
                return;
            }
            List<DocumentSnapshot> published = task.getResult();
            if (published.isEmpty()) {
                binding.status.setText(R.string.review_no_published);
                return;
            }
            String[] labels = published.stream().map(this::row).toArray(String[]::new);
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(R.string.review_manage_published)
                .setItems(labels, (dialog, position) -> confirmWithdrawal(published.get(position)))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
        });
    }

    private void confirmWithdrawal(DocumentSnapshot report) {
        if (!active() || writing) return;
        EditText input = new EditText(this);
        input.setHint(R.string.review_reason);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(500)});
        androidx.appcompat.app.AlertDialog dialog = new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle(R.string.review_withdraw)
            .setMessage(row(report))
            .setView(input)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.review_withdraw, null)
            .show();
        dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String reason = input.getText().toString().trim();
            if (reason.length() < 20) {
                input.setError(getString(R.string.review_invalid_reason));
                return;
            }
            if (!active() || writing) return;
            writing = true;
            dialog.dismiss();
            repository.withdraw(reviewer.getUid(), report.getId(), reason).addOnCompleteListener(task -> {
                if (!active()) return;
                writing = false;
                binding.status.setText(task.isSuccessful() ? R.string.review_withdrawn : R.string.review_write_error);
            });
        });
    }

    private void load(boolean append) {
        if (!active() || loading) return;
        loading = true;
        binding.status.setText(R.string.review_loading);
        binding.refresh.setEnabled(false);
        binding.more.setEnabled(false);
        binding.pending.setEnabled(false);
        repository.pending(reviewer.getUid(), append ? cursor : null).addOnCompleteListener(task -> {
            if (!active()) return;
            loading = false;
            binding.refresh.setEnabled(true);
            binding.more.setEnabled(true);
            binding.pending.setEnabled(true);
            if (!task.isSuccessful()) {
                binding.status.setText(R.string.review_read_error);
                return;
            }
            ReviewerRepository.Page page = task.getResult();
            if (!append) {
                reports.clear();
                adapter.clear();
            }
            for (DocumentSnapshot report : page.pending) {
                reports.add(report);
                adapter.add(row(report));
            }
            cursor = page.cursor;
            binding.more.setVisibility(cursor == null ? View.GONE : View.VISIBLE);
            binding.status.setText(reports.isEmpty() ? getString(R.string.review_empty) : "");
        });
    }

    private String row(DocumentSnapshot report) {
        Timestamp time = report.getTimestamp("createdAt");
        String row = getString(R.string.review_row, report.getString("zoneId"),
            report.getString("incidentType"), time == null ? "" : DateFormat.getDateTimeInstance().format(time.toDate()));
        return ReviewerRepository.isDemo(report) ? getString(R.string.review_demo_row, row) : row;
    }

    private void showReport(DocumentSnapshot report) {
        if (!active() || loading) return;
        selected = report;
        boolean demo = ReviewerRepository.isDemo(report);
        binding.title.setText(R.string.review_detail);
        binding.status.setText("");
        binding.queue.setVisibility(View.GONE);
        binding.detail.setVisibility(View.VISIBLE);
        binding.detail.scrollTo(0, 0);
        binding.report.setText(getString(R.string.review_report_details, row(report),
            report.getString("reportedSeverity"), report.getString("description")));
        binding.reason.setText("");
        binding.source.setText("");
        binding.sourceLayout.setVisibility(demo ? View.GONE : View.VISIBLE);
        binding.approve.setText(demo ? R.string.review_demo_approve : R.string.review_approve);
        binding.approve.setEnabled(!demo);
        binding.reason.setError(null);
        binding.source.setError(null);
        binding.photoStatus.setText(R.string.review_photo_loading);
        new LocalBackendClient().loadReviewerPhoto(reviewer, report.getId(), image -> {
            if (!active() || selected != report) return;
            binding.photo.setImageBitmap(image);
            binding.photo.setVisibility(image == null ? View.GONE : View.VISIBLE);
            binding.photoStatus.setText(image == null ? getString(R.string.review_photo_unavailable) : "");
            if (demo) binding.approve.setEnabled(image != null);
        });
    }

    private void showQueue() {
        selected = null;
        binding.photo.setImageDrawable(null);
        binding.photo.setVisibility(View.GONE);
        binding.report.setText("");
        binding.reason.setText("");
        binding.source.setText("");
        binding.detail.setVisibility(View.GONE);
        binding.queue.setVisibility(View.VISIBLE);
        binding.title.setText(R.string.review_pending);
        binding.status.setText(reports.isEmpty() ? getString(R.string.review_empty) : "");
    }

    private void leave() {
        if (writing) return;
        if (selected == null) finish();
        else showQueue();
    }

    private void confirm(boolean approve) {
        if (!active() || selected == null || writing) return;
        String reason = Objects.toString(binding.reason.getText(), "").trim();
        String source = Objects.toString(binding.source.getText(), "").trim();
        if (reason.length() < 20 || reason.length() > 500) {
            binding.reason.setError(getString(R.string.review_invalid_reason));
            return;
        }
        boolean demo = ReviewerRepository.isDemo(selected);
        if (approve && !demo && !validSource(source)) {
            binding.source.setError(getString(R.string.review_invalid_source));
            return;
        }
        int approval = demo ? R.string.review_demo_approve : R.string.review_approve;
        int confirmation = demo ? R.string.review_demo_confirm : R.string.review_approve_confirm;
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setMessage(approve ? confirmation : R.string.review_reject_confirm)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(approve ? approval : R.string.review_reject,
                (dialog, button) -> decide(approve, reason, source))
            .show();
    }

    private boolean validSource(String source) {
        try {
            URI url = URI.create(source);
            return "https".equals(url.getScheme()) && url.getHost() != null && url.getUserInfo() == null;
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    private void decide(boolean approve, String reason, String source) {
        if (!active() || selected == null || writing) return;
        boolean demo = ReviewerRepository.isDemo(selected);
        writing = true;
        binding.approve.setEnabled(false);
        binding.reject.setEnabled(false);
        repository.decide(reviewer.getUid(), selected.getId(), approve, reason, source).addOnCompleteListener(task -> {
            if (!active()) return;
            writing = false;
            binding.approve.setEnabled(!demo || binding.photo.getVisibility() == View.VISIBLE);
            binding.reject.setEnabled(true);
            if (task.isSuccessful()) {
                int approved = demo ? R.string.review_demo_published : R.string.review_saved_approval;
                Toast.makeText(this, approve ? approved : R.string.review_saved_rejection,
                    Toast.LENGTH_LONG).show();
                showQueue();
                load(false);
            } else if (task.getException() instanceof FirebaseFirestoreException
                    && ((FirebaseFirestoreException) task.getException()).getCode()
                        == FirebaseFirestoreException.Code.FAILED_PRECONDITION) {
                Toast.makeText(this, R.string.review_conflict, Toast.LENGTH_LONG).show();
                showQueue();
                load(false);
            } else {
                binding.status.setText(R.string.review_write_error);
            }
        });
    }
}
