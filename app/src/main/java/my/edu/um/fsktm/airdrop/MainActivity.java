package my.edu.um.fsktm.airdrop;

import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;
import my.edu.um.fsktm.airdrop.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private boolean sawAuthenticatedUser = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.navHostFragment);
        if (navHost != null) {
            NavController navController = navHost.getNavController();
            NavigationUI.setupWithNavController(binding.bottomNavView, navController);
            navController.addOnDestinationChangedListener((controller, destination, args) -> {
                int id = destination.getId();
                binding.bottomNavView.setVisibility(id == R.id.loginFragment ? View.GONE : View.VISIBLE);
            });

            AirdropApp app = (AirdropApp) getApplication();
            app.getAuthRepository().getCurrentUser().observe(this, user -> {
                if (user != null) {
                    sawAuthenticatedUser = true;
                    return;
                }
                if (sawAuthenticatedUser
                        && navController.getCurrentDestination() != null
                        && navController.getCurrentDestination().getId() != R.id.loginFragment) {
                    NavOptions options = new NavOptions.Builder()
                            .setPopUpTo(R.id.nav_graph, true)
                            .build();
                    navController.navigate(R.id.loginFragment, null, options);
                }
            });
        }
    }
}
