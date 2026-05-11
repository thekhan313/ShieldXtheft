package com.shieldx.antitheft

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.NavigationUI
import com.shieldx.antitheft.databinding.ActivityMainBinding
import com.shieldx.antitheft.utils.PermissionUtils
import com.shieldx.antitheft.viewmodel.MainViewModel

// No @AndroidEntryPoint annotation
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController
    private lateinit var appBarConfig: AppBarConfiguration
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupNavigation()
        setupDrawer()
        PermissionUtils.requestAllPermissions(this)
    }

    private fun setupNavigation() {
        val navHost = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHost.navController
        appBarConfig = AppBarConfiguration(
            setOf(R.id.homeFragment),
            binding.drawerLayout
        )
        setSupportActionBar(binding.toolbar)
        NavigationUI.setupActionBarWithNavController(this, navController, appBarConfig)
        NavigationUI.setupWithNavController(binding.navView, navController)
    }

    private fun setupDrawer() {
        binding.navView.setNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home          -> navController.navigate(R.id.homeFragment)
                R.id.nav_gallery       -> navController.navigate(R.id.galleryFragment)
                R.id.nav_history       -> navController.navigate(R.id.historyFragment)
                R.id.nav_settings      -> navController.navigate(R.id.settingsFragment)
                R.id.nav_sensitivity   -> navController.navigate(R.id.sensitivityFragment)
                R.id.nav_battery_guide -> navController.navigate(R.id.batteryGuideFragment)
                R.id.nav_dark_mode     -> viewModel.toggleDarkMode()
                R.id.nav_about         -> navController.navigate(R.id.aboutFragment)
                R.id.nav_share         -> shareApp()
                R.id.nav_rate          -> rateApp()
                R.id.nav_exit          -> finish()
            }
            binding.drawerLayout.closeDrawers()
            true
        }
    }

    override fun onSupportNavigateUp(): Boolean =
        NavigationUI.navigateUp(navController, appBarConfig) || super.onSupportNavigateUp()

    private fun shareApp() {}
    private fun rateApp()  {}
}