package io.github.mobdev

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.TextView
import android.widget.Button
import android.app.AlertDialog
import android.widget.LinearLayout
import android.view.LayoutInflater
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var statusText: TextView
    private lateinit var refreshButton: Button

    // launcher для запроса разрешения
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            loadContacts()
        } else {
            statusText.text = getString(R.string.no_permission)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        recyclerView = findViewById(R.id.recyclerView)
        statusText = findViewById(R.id.statusText)
        refreshButton = findViewById(R.id.refreshButton)

        recyclerView.layoutManager = LinearLayoutManager(this)

        refreshButton.setOnClickListener {
            recyclerView.postDelayed({
                checkPermission()
            }, 500)
        }
    }

    override fun onResume() {
        super.onResume()
        checkPermission()
    }

    // проверка разрешения
    private fun checkPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_CONTACTS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            loadContacts()
        } else {
            permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    // загрузка контактов
    private fun loadContacts() {
        val contacts = fetchAllContacts()

        statusText.text = ""

        // пересоздаем adapter каждый раз
        val adapter = ContactAdapter(contacts) { contact ->

            val view = LayoutInflater.from(this)
                .inflate(R.layout.dialog_contact, null)

            val nameText = view.findViewById<TextView>(R.id.nameText)
            val phonesContainer = view.findViewById<LinearLayout>(R.id.phonesContainer)
            val emailsContainer = view.findViewById<LinearLayout>(R.id.emailsContainer)

            nameText.text = contact.name ?: getString(R.string.no_name)

            phonesContainer.removeAllViews()
            emailsContainer.removeAllViews()

            if (contact.phones.isEmpty()) {
                val tv = TextView(this)
                tv.text = getString(R.string.no_phone)
                phonesContainer.addView(tv)
            } else {
                contact.phones.forEach {
                    val tv = TextView(this)
                    tv.text = "• $it"
                    phonesContainer.addView(tv)
                }
            }

            if (contact.emails.isEmpty()) {
                val tv = TextView(this)
                tv.text = getString(R.string.no_email)
                emailsContainer.addView(tv)
            } else {
                contact.emails.forEach {
                    val tv = TextView(this)
                    tv.text = "• $it"
                    emailsContainer.addView(tv)
                }
            }
            // открытие окна с инфой
            AlertDialog.Builder(this)
                .setTitle(getString(R.string.contact_info_title))
                .setView(view)
                .setPositiveButton(getString(R.string.ok), null)
                .show()
        }

        recyclerView.adapter = adapter
    }
}