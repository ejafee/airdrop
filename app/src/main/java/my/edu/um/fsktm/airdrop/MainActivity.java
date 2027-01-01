package my.edu.um.fsktm.airdrop;

import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import my.edu.um.fsktm.airdrop.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewGroup.MarginLayoutParams navLp =
                (ViewGroup.MarginLayoutParams) binding.bottomNavView.getLayoutParams();
        int origLeft = navLp.leftMargin;
        int origRight = navLp.rightMargin;
        int origBottom = navLp.bottomMargin;
        ViewCompat.setOnApplyWindowInsetsListener(binding.bottomNavView, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, 0, 0, 0);
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
            lp.leftMargin = origLeft + bars.left;
            lp.rightMargin = origRight + bars.right;
            lp.bottomMargin = origBottom + bars.bottom;
            v.setLayoutParams(lp);
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(binding.bottomNavView);

        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.navHostFragment);
        if (navHost != null) {
            NavController navController = navHost.getNavController();

            binding.bottomNavView.setOnItemSelectedListener(item -> {
                int targetId = item.getItemId();
                if (navController.getCurrentDestination() != null
                        && navController.getCurrentDestination().getId() == targetId) {
                    return true;
                }
                NavOptions options = new NavOptions.Builder()
                        .setLaunchSingleTop(true)
                        .setPopUpTo(R.id.mapFragment, false, false)
                        .build();
                navController.navigate(targetId, null, options);
                return true;
            });

            navController.addOnDestinationChangedListener((controller, destination, args) -> {
                int id = destination.getId();
                binding.bottomNavView.setVisibility(id == R.id.loginFragment ? View.GONE : View.VISIBLE);
                MenuItem menuItem = binding.bottomNavView.getMenu().findItem(id);
                if (menuItem != null) {
                    menuItem.setChecked(true);
                }
            });

            AirdropApp app = (AirdropApp) getApplication();
            app.getAuthRepository().getCurrentUser().observe(this, user -> {
                if (user == null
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
