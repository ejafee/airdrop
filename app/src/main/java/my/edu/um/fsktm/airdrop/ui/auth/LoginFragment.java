package my.edu.um.fsktm.airdrop.ui.auth;

import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import my.edu.um.fsktm.airdrop.AirdropApp;
import my.edu.um.fsktm.airdrop.R;
import my.edu.um.fsktm.airdrop.data.repository.AuthRepository;
import my.edu.um.fsktm.airdrop.databinding.FragmentLoginBinding;
import my.edu.um.fsktm.airdrop.model.Callback;
import my.edu.um.fsktm.airdrop.model.UserProfileEntity;

/**
 * Auth screen supporting email/password sign-in, registration dialog, and instant
 * Demo Student / Demo JPPHB Admin shortcuts.
 */
public class LoginFragment extends Fragment {
    private static final String[] FACULTIES = {
            "FSKTM", "Engineering", "Main Library", "DTC", "Science"
    };

    private FragmentLoginBinding binding;
    private AuthRepository authRepository;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AirdropApp app = (AirdropApp) requireActivity().getApplication();
        authRepository = app.getAuthRepository();

        binding.btnSignIn.setOnClickListener(v -> handleSignIn());
        binding.btnRegister.setOnClickListener(v -> showRegisterDialog());
        binding.btnDemoStudent.setOnClickListener(v -> handleDemoSignIn(
                "student@siswa.um.edu.my", false, "Signed in as Demo Student"));
        binding.btnDemoAdmin.setOnClickListener(v -> handleDemoSignIn(
                "jpphb@um.edu.my", true, "Signed in as JPPHB Admin"));
    }

    private void handleSignIn() {
        String email = binding.etEmail.getText() != null
                ? binding.etEmail.getText().toString().trim()
                : "";
        String password = binding.etPassword.getText() != null
                ? binding.etPassword.getText().toString()
                : "";

        if (email.isEmpty() || !email.contains("@")) {
            binding.etEmail.setError("Enter a valid UM email");
            return;
        }
        if (password.length() < 4) {
            binding.etPassword.setError("Password must be at least 4 characters");
            return;
        }

        setButtonsEnabled(false);
        authRepository.signIn(email, password, new Callback<UserProfileEntity>() {
            @Override
            public void onSuccess(UserProfileEntity result) {
                if (!isAdded()) return;
                setButtonsEnabled(true);
                navigateToMap();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                setButtonsEnabled(true);
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void handleDemoSignIn(String email, boolean isAdmin, String successToast) {
        setButtonsEnabled(false);
        authRepository.signIn(email, "demo1234", new Callback<UserProfileEntity>() {
            @Override
            public void onSuccess(UserProfileEntity result) {
                if (!isAdded()) return;
                authRepository.toggleDemoAdminMode(isAdmin);
                setButtonsEnabled(true);
                Toast.makeText(requireContext(), successToast, Toast.LENGTH_SHORT).show();
                navigateToMap();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                setButtonsEnabled(true);
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showRegisterDialog() {
        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * requireContext().getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);

        EditText etName = new EditText(requireContext());
        etName.setHint("Full name");
        container.addView(etName);

        EditText etRegEmail = new EditText(requireContext());
        etRegEmail.setHint("UM Email");
        etRegEmail.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        container.addView(etRegEmail);

        Spinner spFaculty = new Spinner(requireContext());
        ArrayAdapter<String> facultyAdapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_dropdown_item, FACULTIES);
        spFaculty.setAdapter(facultyAdapter);
        container.addView(spFaculty);

        EditText etRegPassword = new EditText(requireContext());
        etRegPassword.setHint("Password (min 4 characters)");
        etRegPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        container.addView(etRegPassword);

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Create Airdrop Account")
                .setView(container)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Register", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positive.setOnClickListener(v -> {
                String name = etName.getText() != null ? etName.getText().toString().trim() : "";
                String email = etRegEmail.getText() != null ? etRegEmail.getText().toString().trim() : "";
                String password = etRegPassword.getText() != null ? etRegPassword.getText().toString() : "";
                String faculty = String.valueOf(spFaculty.getSelectedItem());

                if (name.isEmpty()) {
                    etName.setError("Name is required");
                    return;
                }
                if (email.isEmpty() || !email.contains("@")) {
                    etRegEmail.setError("Enter a valid UM email");
                    return;
                }
                if (password.length() < 4) {
                    etRegPassword.setError("Password must be at least 4 characters");
                    return;
                }

                positive.setEnabled(false);
                authRepository.register(name, email, password, faculty, new Callback<UserProfileEntity>() {
                    @Override
                    public void onSuccess(UserProfileEntity result) {
                        if (!isAdded()) return;
                        Toast.makeText(requireContext(), "Account created", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                        navigateToMap();
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;
                        positive.setEnabled(true);
                        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                    }
                });
            });
        });
        dialog.show();
    }

    private void setButtonsEnabled(boolean enabled) {
        if (binding == null) return;
        binding.btnSignIn.setEnabled(enabled);
        binding.btnRegister.setEnabled(enabled);
        binding.btnDemoStudent.setEnabled(enabled);
        binding.btnDemoAdmin.setEnabled(enabled);
    }

    private void navigateToMap() {
        NavHostFragment.findNavController(this).navigate(R.id.mapFragment);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
