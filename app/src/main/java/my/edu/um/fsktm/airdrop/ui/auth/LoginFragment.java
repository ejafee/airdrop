package my.edu.um.fsktm.airdrop.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import my.edu.um.fsktm.airdrop.AirdropApp;
import my.edu.um.fsktm.airdrop.R;
import my.edu.um.fsktm.airdrop.data.repository.AuthRepository;
import my.edu.um.fsktm.airdrop.databinding.DialogRegisterBinding;
import my.edu.um.fsktm.airdrop.databinding.FragmentLoginBinding;
import my.edu.um.fsktm.airdrop.model.Callback;
import my.edu.um.fsktm.airdrop.model.UserProfileEntity;

/**
 * Auth screen supporting email/password sign-in, Zareef's custom registration dialog,
 * and instant Demo Student / Demo JPPHB Admin shortcuts.
 */
public class LoginFragment extends Fragment {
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
        DialogRegisterBinding regBinding = DialogRegisterBinding.inflate(getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setView(regBinding.getRoot())
                .create();

        regBinding.btnBackToSignIn.setOnClickListener(v -> dialog.dismiss());
        regBinding.btnCreateAccount.setOnClickListener(v -> {
            String name = regBinding.etRegisterName.getText() != null
                    ? regBinding.etRegisterName.getText().toString().trim()
                    : "";
            String email = regBinding.etRegisterEmail.getText() != null
                    ? regBinding.etRegisterEmail.getText().toString().trim()
                    : "";
            String password = regBinding.etRegisterPassword.getText() != null
                    ? regBinding.etRegisterPassword.getText().toString()
                    : "";
            String faculty = regBinding.etRegisterFaculty.getText() != null
                    ? regBinding.etRegisterFaculty.getText().toString().trim()
                    : "";
            if (faculty.isEmpty()) faculty = "FSKTM";

            if (name.isEmpty()) {
                regBinding.etRegisterName.setError("Name is required");
                return;
            }
            if (email.isEmpty() || !email.contains("@")) {
                regBinding.etRegisterEmail.setError("Enter a valid UM email");
                return;
            }
            if (password.length() < 4) {
                regBinding.etRegisterPassword.setError("Password must be at least 4 characters");
                return;
            }

            regBinding.btnCreateAccount.setEnabled(false);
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
                    regBinding.btnCreateAccount.setEnabled(true);
                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                }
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
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.loginFragment, true)
                .build();
        NavHostFragment.findNavController(this).navigate(R.id.mapFragment, null, options);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
