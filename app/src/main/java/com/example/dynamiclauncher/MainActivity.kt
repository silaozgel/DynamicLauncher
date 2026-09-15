package com.example.dynamiclauncher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.view.View
import android.widget.Button
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.*

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var tts: TextToSpeech
    private lateinit var recyclerView: RecyclerView
    private lateinit var customSettingsButton: Button
    private lateinit var systemSettingsButton: Button
    private lateinit var hiddenTrigger: View
    private var isTtsInitialized = false
    private var adapter: AppAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tts = TextToSpeech(this, this)
        recyclerView = findViewById(R.id.recyclerView)
        customSettingsButton = findViewById(R.id.customSettingsButton)
        systemSettingsButton = findViewById(R.id.systemSettingsButton)
        hiddenTrigger = findViewById(R.id.hiddenTrigger)

        recyclerView.layoutManager = LinearLayoutManager(this)

        customSettingsButton.setOnClickListener {
            startActivity(Intent(this, CustomSettingsActivity::class.java))
        }

        systemSettingsButton.setOnClickListener {
            val intent = Intent(Settings.ACTION_HOME_SETTINGS)
            startActivity(intent)
        }

        hiddenTrigger.setOnLongClickListener {
            startActivity(Intent(this, AppSelectionActivity::class.java))
            true
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Do nothing
            }
        })

        setupDragAndDrop()
    }

    private fun setupDragAndDrop() {
        val itemTouchHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN, 0
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                val fromPos = viewHolder.bindingAdapterPosition
                val toPos = target.bindingAdapterPosition
                adapter?.onItemMove(fromPos, toPos)
                return true
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {}

            override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
                super.clearView(recyclerView, viewHolder)
                saveAppOrder()
            }
        })
        itemTouchHelper.attachToRecyclerView(recyclerView)
    }

    private fun saveAppOrder() {
        val currentApps = adapter?.apps ?: return
        val csv = currentApps.joinToString(",") { it.packageName }
        val sharedPrefs = getSharedPreferences("LauncherPrefs", Context.MODE_PRIVATE)
        sharedPrefs.edit().putString("selected_apps_ordered", csv).apply()
    }

    override fun onResume() {
        super.onResume()
        checkDefaultLauncher()
        loadApps()
    }

    private fun checkDefaultLauncher() {
        val intent = Intent(Intent.ACTION_MAIN)
        intent.addCategory(Intent.CATEGORY_HOME)
        val resolveInfo = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        val currentDefaultHome = resolveInfo?.activityInfo?.packageName

        if (currentDefaultHome != packageName) {
            AlertDialog.Builder(this)
                .setTitle("Varsayılan Seçimi")
                .setMessage("Ana ekran olarak ayarlamayı onaylıyor musunuz?")
                .setPositiveButton("EVET") { _, _ ->
                    val homeIntent = Intent(Settings.ACTION_HOME_SETTINGS)
                    startActivity(homeIntent)
                }
                .setNegativeButton("HAYIR", null)
                .show()
        }
    }

    private fun loadApps() {
        val sharedPrefs = getSharedPreferences("LauncherPrefs", Context.MODE_PRIVATE)
        val csv = sharedPrefs.getString("selected_apps_ordered", null)
        val selectedAppsList = csv?.split(",")?.filter { it.isNotEmpty() }

        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = pm.queryIntentActivities(intent, 0)
        val appMap = mutableMapOf<String, AppModel>()

        for (resolveInfo in resolveInfos) {
            val packageName = resolveInfo.activityInfo.packageName
            if (packageName != applicationContext.packageName) {
                val name = resolveInfo.loadLabel(pm).toString()
                val icon = resolveInfo.loadIcon(pm)
                appMap[packageName] = AppModel(name, packageName, icon)
            }
        }

        val finalAppList = mutableListOf<AppModel>()
        if (selectedAppsList != null) {
            // Show selected apps in order
            for (pkg in selectedAppsList) {
                appMap[pkg]?.let { finalAppList.add(it) }
            }
        } else {
            // No selection yet, show all sorted alphabetically
            finalAppList.addAll(appMap.values)
            finalAppList.sortBy { it.name.lowercase() }
        }

        adapter = AppAdapter(finalAppList) { app ->
            speak(app.name)
            val launchIntent = pm.getLaunchIntentForPackage(app.packageName)
            if (launchIntent != null) {
                startActivity(launchIntent)
            } else {
                Toast.makeText(this, "Açamadım", Toast.LENGTH_SHORT).show()
            }
        }
        recyclerView.adapter = adapter
    }

    private fun speak(text: String) {
        if (isTtsInitialized) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale("tr")
            isTtsInitialized = true
        }
    }

    override fun onDestroy() {
        if (::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }
        super.onDestroy()
    }
}
