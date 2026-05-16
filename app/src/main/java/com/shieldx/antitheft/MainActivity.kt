package com.shieldx.antitheft

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.drawerlayout.widget.DrawerLayout
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.NavigationUI
import com.google.android.material.navigation.NavigationView
import com.shieldx.antitheft.databinding.ActivityMainBinding
import com.shieldx.antitheft.utils.PermissionUtils
import com.shieldx.antitheft.viewmodel.MainViewModel

/**
 * Root Activity.
 *
 * Changes from original:
 *  - DrawerLayout → CoordinatorLayout (activity_main.xml)
 *  - NavigationDrawer → BottomNavigationView
 *  - AppBarConfiguration top-level set now includes all four bottom-nav tabs
 *    so none of them shows a back arrow in the Toolbar.
 *
 * Everything else (splash screen, PermissionUtils, MainViewModel,
 * NavController, Toolbar) is untouched.
 *
 * Compatible API 26 → 35.
 */
class MainActivity : AppCompatActivity() {
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navigationView: NavigationView
    private lateinit var toggle: ActionBarDrawerToggle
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
        PermissionUtils.requestAllPermissions(this)
    }

    private fun setupNavigation() {

        // NavController
        val navHost = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment

        navController = navHost.navController

        // Views from binding (IMPORTANT FIX)
        drawerLayout = binding.drawerLayout
        navigationView = binding.navigationView

        // Toolbar
        setSupportActionBar(binding.toolbar)

        // AppBar config (Bottom tabs = top level)
        appBarConfig = AppBarConfiguration(
            setOf(
                R.id.pocketFragment,
                R.id.motionFragment,
                R.id.chargerFragment,
                R.id.settingsFragment
            ),
            drawerLayout // IMPORTANT: enables hamburger icon
        )

        // Connect ActionBar + NavController
        NavigationUI.setupActionBarWithNavController(
            this,
            navController,
            appBarConfig
        )

        // Bottom Navigation
        NavigationUI.setupWithNavController(
            binding.bottomNavView,
            navController
        )

        // Drawer click handling
        navigationView.setNavigationItemSelectedListener { item ->

            when (item.itemId) {

                R.id.menu_intruder_pictures -> {
                    navController.navigate(R.id.galleryFragment)
                }

                R.id.menu_alarm_history -> {
                    navController.navigate(R.id.historyFragment)
                }

                R.id.menu_about -> {
                    navController.navigate(R.id.aboutFragment)
                }
                R.id.menu_share -> {

                    val appLink = "https://play.google.com/store/apps/details?id=${packageName}"

                    val shareIntent = Intent(Intent.ACTION_SEND)
                    shareIntent.type = "text/plain"
                    shareIntent.putExtra(Intent.EXTRA_SUBJECT, "ShieldX Anti-Theft")
                    shareIntent.putExtra(
                        Intent.EXTRA_TEXT,
                        "Protect your phone with ShieldX Anti-Theft App:\n$appLink"
                    )

                    startActivity(Intent.createChooser(shareIntent, "Share via"))
                }

                R.id.menu_rate -> {

                    val uri = Uri.parse("market://details?id=$packageName")
                    val goToMarket = Intent(Intent.ACTION_VIEW, uri)

                    goToMarket.addFlags(
                        Intent.FLAG_ACTIVITY_NO_HISTORY or
                                Intent.FLAG_ACTIVITY_NEW_DOCUMENT or
                                Intent.FLAG_ACTIVITY_MULTIPLE_TASK
                    )

                    try {
                        startActivity(goToMarket)
                    } catch (e: ActivityNotFoundException) {

                        startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse(
                                    "https://play.google.com/store/apps/details?id=$packageName"
                                )
                            )
                        )
                    }
                }
                R.id.menu_exit -> {
                    finish()
                }
            }

            drawerLayout.closeDrawers()
            true
        }



    }

    override fun onSupportNavigateUp(): Boolean =
        NavigationUI.navigateUp(navController, appBarConfig) || super.onSupportNavigateUp()
}
