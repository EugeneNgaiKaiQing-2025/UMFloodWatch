package com.um.floodwatch.ui.profile;

import android.os.Bundle;
import android.util.Patterns;
import android.view.*;
import android.widget.ArrayAdapter;
import androidx.annotation.*;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.firebase.firestore.DocumentSnapshot;
import com.um.floodwatch.R;
import com.um.floodwatch.databinding.DialogAccountFormBinding;
import com.um.floodwatch.databinding.FragmentProfileBinding;
import java.util.*;

public final class ProfileFragment extends Fragment {
    private FragmentProfileBinding binding;
    private ProfileViewModel vm;
    private DocumentSnapshot profile;
    private static final String[] ROLES = {"STUDENT", "STAFF", "VISITOR"};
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
        binding.verify.setOnClickListener(v -> vm.verify());
        binding.edit.setOnClickListener(v -> form("edit"));
        binding.retry.setOnClickListener(v -> { if (profile == null) vm.refresh(); else form("recover"); });
        binding.commute.setOnClickListener(v -> chooseMode());
        binding.zones.setOnClickListener(v -> chooseZones());
        vm.state().observe(getViewLifecycleOwner(), this::render);
    }
    @Override public void onResume() { super.onResume(); if (vm != null) vm.reloadUser(); }
    private void visible(View v, boolean show) { v.setVisibility(show ? View.VISIBLE : View.GONE); }
    private void render(ProfileViewModel.State s) {
        if (binding == null) return;
        profile = s.profile;
        boolean signed = s.user != null && !s.user.isAnonymous();
        boolean ready = signed && profile != null && profile.exists();
        binding.accountDetails.setText(!signed ? (s.user == null ? "Sign in to manage your profile." : "Guest · Restricted access")
            : (ready ? initials(profile.getString("name")) + " · " + profile.getString("name") + "\n" + profile.getString("role") + "\n" : "") +
            s.user.getEmail() + "\n" + (s.user.isEmailVerified() ? "Email verified" : "Email not verified") +
            (ready ? "\nCommute: " + profile.getString("commuteMode") + "\nSubscribed zones: " + subscriptions().size() : ""));
        binding.message.setText(s.message == null ? "" : s.message);
        visible(binding.progress, s.busy);
        visible(binding.register, !signed); visible(binding.login, !signed); visible(binding.guest, s.user == null);
        visible(binding.logout, s.user != null); visible(binding.verify, signed && !s.user.isEmailVerified());
        visible(binding.edit, ready); visible(binding.commute, ready); visible(binding.zones, ready);
        visible(binding.retry, signed && !s.busy && !ready);
        binding.retry.setText(profile == null ? "Retry loading profile" : "Complete profile");
        for (View v : new View[]{binding.register,binding.login,binding.guest,binding.logout,binding.verify,
            binding.edit,binding.commute,binding.zones,binding.retry}) v.setEnabled(!s.busy);
    }
    private String initials(String name) {
        if (name == null || name.trim().isEmpty()) return "?";
        String[] parts = name.trim().split("\\s+");
        return (parts[0].substring(0, 1) + (parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "")).toUpperCase(Locale.ROOT);
    }
    private String value(android.widget.EditText v) { return v.getText() == null ? "" : v.getText().toString(); }
    private void form(String mode) {
        DialogAccountFormBinding f = DialogAccountFormBinding.inflate(getLayoutInflater());
        boolean reg = mode.equals("register"), recover = mode.equals("recover"), edit = mode.equals("edit");
        boolean login = mode.equals("login"), reset = mode.equals("reset");
        visible(f.nameLayout, reg || recover || edit); visible(f.role, reg || recover);
        visible(f.emailLayout, reg || login || reset); visible(f.passwordLayout, reg || login);
        visible(f.confirmLayout, reg);
        f.role.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, ROLES));
        if (edit && profile != null) f.name.setText(profile.getString("name"));
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
            .setTitle(reg ? "Create account" : recover ? "Complete profile" : edit ? "Edit name" : reset ? "Reset password" : "Sign in")
            .setView(f.getRoot()).setNegativeButton("Cancel", null)
            .setNeutralButton(login ? "Reset password" : "", null)
            .setPositiveButton("Continue", null).create();
        dialog.setOnShowListener(d -> {
            if (login) dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> { dialog.dismiss(); form("reset"); });
            else dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setVisibility(View.GONE);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String name = value(f.name).trim(), email = value(f.email).trim(), pass = value(f.password);
                if ((reg || recover || edit) && (name.isEmpty() || name.length() > 80)) {
                    f.nameLayout.setError("Enter a name up to 80 characters"); return;
                }
                if ((reg || login || reset) && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    f.emailLayout.setError("Enter a valid email"); return;
                }
                if ((reg && pass.length() < 8) || (login && pass.isEmpty())) { f.passwordLayout.setError("Enter at least 8 characters"); return; }
                if (reg && !pass.equals(value(f.confirm))) { f.confirmLayout.setError("Passwords do not match"); return; }
                String role = String.valueOf(f.role.getSelectedItem());
                dialog.dismiss();
                if (reg) vm.register(name, role, email, pass);
                else if (recover) vm.recover(name, role);
                else if (edit) vm.update("name", name);
                else if (reset) vm.reset(email);
                else vm.login(email, pass);
            });
        });
        dialog.show();
    }
    private void chooseMode() {
        new AlertDialog.Builder(requireContext()).setTitle("Commute preference")
            .setItems(new String[]{"Walking", "Driving", "Motorcycling"}, (d, i) -> vm.update("commuteMode", MODES[i])).show();
    }
    private List<String> subscriptions() {
        List<String> ids = profile == null ? null : (List<String>) profile.get("subscribedZoneIds");
        return ids == null ? Collections.emptyList() : ids;
    }
    private void chooseZones() {
        vm.zones().addOnCompleteListener(t -> {
            if (binding == null || !isAdded()) return;
            if (!t.isSuccessful()) { new AlertDialog.Builder(requireContext()).setMessage("Unable to load zones. Check your connection.").setPositiveButton("OK", null).show(); return; }
            List<DocumentSnapshot> docs = t.getResult().getDocuments();
            if (docs.isEmpty()) { new AlertDialog.Builder(requireContext()).setMessage("No campus zones available.").setPositiveButton("OK", null).show(); return; }
            String[] names = new String[docs.size()];
            boolean[] checked = new boolean[docs.size()];
            List<String> selected = new ArrayList<>(subscriptions());
            for (int i = 0; i < docs.size(); i++) {
                names[i] = docs.get(i).getString("name");
                if (names[i] == null) names[i] = docs.get(i).getId();
                checked[i] = selected.contains(docs.get(i).getId());
            }
            new AlertDialog.Builder(requireContext()).setTitle("Campus zones · up to 5")
                .setMultiChoiceItems(names, checked, (d, i, on) -> checked[i] = on)
                .setNegativeButton("Cancel", null).setPositiveButton("Save", (d, w) -> {
                    List<String> out = new ArrayList<>();
                    for (int i = 0; i < docs.size(); i++) if (checked[i]) out.add(docs.get(i).getId());
                    if (out.size() <= 5) vm.update("subscribedZoneIds", out);
                    else new AlertDialog.Builder(requireContext()).setMessage("Select at most five zones.").setPositiveButton("OK", null).show();
                }).show();
        });
    }
    @Override public void onDestroyView() { binding = null; super.onDestroyView(); }
}
