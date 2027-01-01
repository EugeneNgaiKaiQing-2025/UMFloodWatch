package com.um.floodwatch.ui.profile;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.um.floodwatch.R;
import com.um.floodwatch.auth.AccountClassification;
import com.um.floodwatch.databinding.DialogAccountFormBinding;
import com.um.floodwatch.databinding.FragmentProfileBinding;
import com.um.floodwatch.ui.review.ReviewerActivity;
import com.um.floodwatch.ui.review.ReviewerRepository;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class ProfileFragment extends Fragment {
    private FragmentProfileBinding binding;
    private ProfileViewModel vm;
    private DocumentSnapshot profile;
    private String checkedReviewerUid;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable cooldownTick = this::updateResendButton;
    private static final String[] MODES = {"WALKING", "DRIVING", "MOTORCYCLING"};

    @Override public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup parent, Bundle state) {
        binding = FragmentProfileBinding.inflate(inflater, parent, false);
        return binding.getRoot();
    }

    @Override public void onViewCreated(@NonNull View view, Bundle state) {
        vm = new ViewModelProvider(this).get(ProfileViewModel.class);
        binding.register.setOnClickListener(v -> form("register"));
        binding.login.setOnClickListener(v -> form("login"));
        binding.guest.setOnClickListener(v -> vm.guest());
        binding.logout.setOnClickListener(v -> vm.logout());
        binding.resendVerification.setOnClickListener(v -> vm.resendVerification());
        binding.checkVerification.setOnClickListener(v -> vm.checkVerification());
        binding.recoverProfile.setOnClickListener(v -> form("recover"));
        binding.backToLogin.setOnClickListener(v -> {
            vm.logout();
            form("login");
        });
        binding.changeAccount.setOnClickListener(v -> vm.logout());
        binding.edit.setOnClickListener(v -> form("edit"));
        binding.resetPassword.setOnClickListener(v -> {
            ProfileViewModel.State current = vm.state().getValue();
            if (current != null && current.user != null && current.user.getEmail() != null) {
                vm.reset(current.user.getEmail());
            }
        });
        binding.retry.setOnClickListener(v -> {
            if (profile != null && !profile.exists()) form("recover");
            else vm.refresh();
        });
        binding.commute.setOnClickListener(v -> chooseMode());
        binding.zones.setOnClickListener(v -> chooseZones());
        binding.reviewReports.setOnClickListener(v ->
            startActivity(new Intent(requireContext(), ReviewerActivity.class)));
        vm.state().observe(getViewLifecycleOwner(), this::render);
    }

    @Override public void onResume() {
        super.onResume();
        if (vm != null) vm.reloadUser();
    }

    private void visible(View view, boolean show) {
        view.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void render(ProfileViewModel.State state) {
        if (binding == null) return;
        profile = state.profile;
        FirebaseUser user = state.user;
        boolean signed = user != null && !user.isAnonymous();
        boolean ready = signed && profile != null && profile.exists();
        boolean verified = signed && user.isEmailVerified();
        AccountClassification.Category category = null;
        if (signed) {
            try {
                category = AccountClassification.classify(user.getEmail());
            } catch (IllegalArgumentException ignored) {
                category = AccountClassification.Category.VISITOR;
            }
        }

        binding.message.setText(state.message == null ? "" : state.message);
        binding.progress.setVisibility(state.busy ? View.VISIBLE : View.GONE);
        binding.accountDetails.setText(user == null
            ? getString(R.string.profile_signed_out)
            : user.isAnonymous() ? getString(R.string.profile_guest_summary) : "");
        visible(binding.accountDetails, user == null || user.isAnonymous());

        visible(binding.accountCard, ready && verified);
        visible(binding.verificationPanel, signed && !verified);
        visible(binding.register, user == null);
        visible(binding.login, user == null);
        visible(binding.guest, user == null);
        visible(binding.logout, user != null);
        visible(binding.edit, ready && verified);
        visible(binding.commute, ready && verified);
        visible(binding.zones, ready && verified);
        visible(binding.resetPassword, ready && verified);
        checkReviewerAccess(ready && verified && category != AccountClassification.Category.VISITOR ? user : null);
        visible(binding.retry, signed && !ready && !state.busy);
        visible(binding.recoverProfile, signed && !ready);
        binding.retry.setText(profile == null
            ? R.string.account_retry
            : R.string.account_complete_profile);

        if (signed && category != null) {
            String categoryLabel = categoryLabel(category);
            if (!verified) {
                binding.verificationEmail.setText(user.getEmail());
                binding.verificationCategoryBadge.setText(categoryLabel);
                applyCategoryBadge(binding.verificationCategoryBadge, category);
            }
            if (ready && verified) {
                String name = profile.getString("name");
                binding.avatar.setText(initials(name));
                binding.avatar.setContentDescription(getString(R.string.profile_avatar_description,
                    name == null ? "" : name));
                binding.accountName.setText(name == null || name.trim().isEmpty()
                    ? getString(R.string.profile_name_missing) : name);
                binding.accountEmail.setText(user.getEmail());
                binding.categoryBadge.setText(categoryLabel);
                applyCategoryBadge(binding.categoryBadge, category);
                binding.verificationBadge.setText(R.string.account_verified_badge);
                applyVerifiedBadge(binding.verificationBadge);
                binding.commuteSummary.setText(getString(R.string.profile_commute_format,
                    value(profile.getString("commuteMode"), "WALKING")));
                List<String> zones = subscriptions();
                binding.zonesSummary.setText(zones.isEmpty()
                    ? getString(R.string.profile_no_subscriptions)
                    : getString(R.string.profile_zones_format, String.join(", ", zones)));
            }
        }
        for (View control : new View[]{binding.register, binding.login, binding.guest, binding.logout,
            binding.edit, binding.commute, binding.zones, binding.resetPassword, binding.retry,
            binding.resendVerification, binding.checkVerification, binding.recoverProfile,
            binding.backToLogin, binding.changeAccount}) {
            control.setEnabled(!state.busy);
        }
        updateResendButton();
    }

    private String categoryLabel(AccountClassification.Category category) {
        switch (category) {
            case STUDENT: return getString(R.string.account_category_student);
            case STAFF: return getString(R.string.account_category_staff);
            case GUEST: return getString(R.string.account_category_guest);
            default: return getString(R.string.account_category_visitor);
        }
    }

    private void checkReviewerAccess(FirebaseUser user) {
        String uid = user == null ? null : user.getUid();
        if (java.util.Objects.equals(checkedReviewerUid, uid)) return;
        checkedReviewerUid = uid;
        binding.reviewReports.setVisibility(View.GONE);
        if (uid == null) return;
        FragmentProfileBinding view = binding;
        new ReviewerRepository().isReviewer(uid).addOnSuccessListener(allowed -> {
            if (binding == view && uid.equals(checkedReviewerUid)) visible(view.reviewReports, allowed);
        });
    }

    private void applyCategoryBadge(TextView view, AccountClassification.Category category) {
        int background;
        int foreground;
        if (category == AccountClassification.Category.STUDENT) {
            background = requireContext().getColor(R.color.profile_student_badge_background);
            foreground = requireContext().getColor(R.color.profile_student_badge_foreground);
        } else if (category == AccountClassification.Category.STAFF) {
            background = requireContext().getColor(R.color.profile_staff_badge_background);
            foreground = requireContext().getColor(R.color.profile_staff_badge_foreground);
        } else {
            background = requireContext().getColor(R.color.profile_visitor_badge_background);
            foreground = requireContext().getColor(R.color.profile_visitor_badge_foreground);
        }
        setBadgeColors(view, background, foreground);
    }

    private void applyVerifiedBadge(TextView view) {
        setBadgeColors(view,
            requireContext().getColor(R.color.profile_verified_badge_background),
            requireContext().getColor(R.color.profile_verified_badge_foreground));
    }

    private void setBadgeColors(TextView view, int background, int foreground) {
        GradientDrawable badge = new GradientDrawable();
        badge.setColor(background);
        badge.setCornerRadius(getResources().getDisplayMetrics().density * 30f);
        view.setBackground(badge);
        view.setTextColor(foreground);
    }

    private void updateResendButton() {
        if (binding == null || vm == null) return;
        handler.removeCallbacks(cooldownTick);
        long remaining = vm.cooldownRemainingMs();
        if (remaining <= 0L) {
            binding.resendVerification.setText(R.string.account_resend_verification);
            ProfileViewModel.State state = vm.state().getValue();
            binding.resendVerification.setEnabled(state == null || !state.busy);
            return;
        }
        long seconds = (remaining + 999L) / 1000L;
        binding.resendVerification.setText(getResources().getQuantityString(R.plurals.account_resend_countdown, (int) seconds, seconds));
        binding.resendVerification.setEnabled(false);
        handler.postDelayed(cooldownTick, 1000L);
    }

    private String initials(String name) {
        if (name == null || name.trim().isEmpty()) return "?";
        String[] parts = name.trim().split("\\s+");
        return (parts[0].substring(0, 1)
            + (parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "")).toUpperCase(Locale.ROOT);
    }

    private String value(android.widget.EditText view) {
        return view.getText() == null ? "" : view.getText().toString();
    }

    private String value(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value;
    }

    private void updateDetectedCategory(DialogAccountFormBinding form, String email) {
        if (!AccountClassification.isValidEmail(email)) {
            form.categoryBadge.setText(R.string.account_category_waiting);
            form.categoryDescription.setText(R.string.account_category_enter_email);
            return;
        }
        AccountClassification.Category category = AccountClassification.classify(email);
        if (category == AccountClassification.Category.STUDENT) {
            form.categoryBadge.setText(R.string.account_category_student);
            form.categoryDescription.setText(R.string.account_category_student_help);
        } else if (category == AccountClassification.Category.STAFF) {
            form.categoryBadge.setText(R.string.account_category_staff);
            form.categoryDescription.setText(R.string.account_category_staff_help);
        } else {
            form.categoryBadge.setText(R.string.account_category_visitor);
            form.categoryDescription.setText(R.string.account_category_visitor_help);
        }
    }

    private void form(String mode) {
        DialogAccountFormBinding form = DialogAccountFormBinding.inflate(getLayoutInflater());
        boolean register = mode.equals("register");
        boolean recover = mode.equals("recover");
        boolean edit = mode.equals("edit");
        boolean login = mode.equals("login");
        boolean reset = mode.equals("reset");
        visible(form.nameLayout, register || recover || edit);
        visible(form.categoryCard, register);
        visible(form.registrationNote, register);
        visible(form.emailLayout, register || login || reset);
        visible(form.passwordLayout, register || login);
        visible(form.confirmLayout, register);
        form.email.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (register) updateDetectedCategory(form, s.toString());
            }
            @Override public void afterTextChanged(Editable editable) {}
        });
        if (edit && profile != null) form.name.setText(profile.getString("name"));
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext())
            .setTitle(register ? R.string.account_register_title
                : recover ? R.string.account_complete_profile
                : edit ? R.string.account_edit_title
                : reset ? R.string.account_reset_title : R.string.account_login_title)
            .setView(form.getRoot())
            .setNegativeButton(android.R.string.cancel, null);
        if (login) builder.setNeutralButton(R.string.account_forgot_password, null);
        int submitLabel = register ? R.string.account_create : login ? R.string.account_sign_in : reset ? R.string.account_send_reset : R.string.account_save;
        AlertDialog dialog = builder.setPositiveButton(submitLabel, null).create();
        dialog.setOnShowListener(ignored -> {
            if (dialog.getWindow() != null) {
                dialog.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
                dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            }
            if (login) {
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                    dialog.dismiss();
                    form("reset");
                });
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String name = value(form.name).trim();
                String email = value(form.email).trim();
                String password = value(form.password);
                form.nameLayout.setError(null);
                form.emailLayout.setError(null);
                form.passwordLayout.setError(null);
                form.confirmLayout.setError(null);
                if ((register || recover || edit) && (name.isEmpty() || name.length() > 80)) {
                    form.nameLayout.setError(getString(R.string.account_name_error));
                    return;
                }
                if ((register || login || reset) && !AccountClassification.isValidEmail(email)) {
                    form.emailLayout.setError(getString(R.string.account_email_error));
                    return;
                }
                if ((register && password.length() < 8) || (login && password.isEmpty())) {
                    form.passwordLayout.setError(getString(R.string.account_password_error));
                    return;
                }
                if (register && !password.equals(value(form.confirm))) {
                    form.confirmLayout.setError(getString(R.string.account_password_mismatch));
                    return;
                }
                dialog.dismiss();
                if (register) vm.register(name, email, password);
                else if (recover) vm.recover(name);
                else if (edit) vm.update("name", name);
                else if (reset) vm.reset(email);
                else vm.login(email, password);
            });
        });
        dialog.show();
    }

    private void chooseMode() {
        new AlertDialog.Builder(requireContext())
            .setTitle(R.string.account_commute_title)
            .setItems(new String[]{"Walking", "Driving", "Motorcycling"},
                (dialog, selected) -> vm.update("commuteMode", MODES[selected]))
            .show();
    }

    private List<String> subscriptions() {
        if (profile == null) return Collections.emptyList();
        Object raw = profile.get("subscribedZoneIds");
        if (!(raw instanceof List<?>)) return Collections.emptyList();
        List<String> result = new ArrayList<>();
        for (Object id : (List<?>) raw) if (id instanceof String) result.add((String) id);
        return result;
    }

    private void chooseZones() {
        vm.zones().addOnCompleteListener(task -> {
            if (binding == null || !isAdded()) return;
            if (!task.isSuccessful()) {
                new AlertDialog.Builder(requireContext())
                    .setMessage(R.string.account_zones_unavailable)
                    .setPositiveButton(android.R.string.ok, null).show();
                return;
            }
            List<DocumentSnapshot> documents = task.getResult().getDocuments();
            if (documents.isEmpty()) {
                new AlertDialog.Builder(requireContext())
                    .setMessage(R.string.account_zones_empty)
                    .setPositiveButton(android.R.string.ok, null).show();
                return;
            }
            String[] names = new String[documents.size()];
            boolean[] checked = new boolean[documents.size()];
            List<String> selected = new ArrayList<>(subscriptions());
            for (int index = 0; index < documents.size(); index++) {
                names[index] = documents.get(index).getString("name");
                if (names[index] == null) names[index] = documents.get(index).getId();
                checked[index] = selected.contains(documents.get(index).getId());
            }
            new AlertDialog.Builder(requireContext())
                .setTitle(R.string.account_zones_title)
                .setMultiChoiceItems(names, checked, (dialog, index, enabled) -> checked[index] = enabled)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.account_save, (dialog, which) -> {
                    List<String> output = new ArrayList<>();
                    for (int index = 0; index < documents.size(); index++) {
                        if (checked[index]) output.add(documents.get(index).getId());
                    }
                    if (output.size() <= 5) vm.update("subscribedZoneIds", output);
                    else new AlertDialog.Builder(requireContext())
                        .setMessage(R.string.account_zones_limit)
                        .setPositiveButton(android.R.string.ok, null).show();
                }).show();
        });
    }

    @Override public void onDestroyView() {
        checkedReviewerUid = null;
        handler.removeCallbacks(cooldownTick);
        binding = null;
        super.onDestroyView();
    }
}
