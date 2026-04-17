package io.github.mobdev

import android.annotation.SuppressLint
import android.content.Context
import android.provider.ContactsContract

@SuppressLint("Range")
fun Context.fetchAllContacts(): List<Contact> {

    val contactsMap = mutableMapOf<Long, ContactBuilder>()

    // получаем все контакты
    contentResolver.query(
        ContactsContract.Contacts.CONTENT_URI,
        null, null, null, null
    )?.use { cursor ->

        while (cursor.moveToNext()) {

            val contactId = cursor.getLong(
                cursor.getColumnIndex(ContactsContract.Contacts._ID)
            )

            val name = cursor.getString(
                cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
            )

            contactsMap[contactId] = ContactBuilder(name)
        }
    }

    // добавляем телефоны
    contentResolver.query(
        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
        null, null, null, null
    )?.use { cursor ->

        while (cursor.moveToNext()) {

            val contactId = cursor.getLong(
                cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            )

            val phone = cursor.getString(
                cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            )

            contactsMap[contactId]?.phones?.add(phone)
        }
    }

    // добавляем email
    contentResolver.query(
        ContactsContract.CommonDataKinds.Email.CONTENT_URI,
        null, null, null, null
    )?.use { cursor ->

        while (cursor.moveToNext()) {

            val contactId = cursor.getLong(
                cursor.getColumnIndex(ContactsContract.CommonDataKinds.Email.CONTACT_ID)
            )

            val email = cursor.getString(
                cursor.getColumnIndex(ContactsContract.CommonDataKinds.Email.ADDRESS)
            )

            contactsMap[contactId]?.emails?.add(email)
        }
    }

    return contactsMap.values.map {
        Contact(
            name = it.name,
            phones = it.phones,
            emails = it.emails
        )
    }
}

// вспомогательный класс для сборки контакта
class ContactBuilder(
    val name: String?
) {
    val phones = mutableListOf<String>()
    val emails = mutableListOf<String>()
}