package lab2.contacts

import android.annotation.SuppressLint
import android.content.Context
import android.provider.ContactsContract

@SuppressLint("Range")
fun Context.fetchAllContacts(): List<Contact>{

    val contacts = mutableListOf<Contact>()
    contentResolver.query(
        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
        null,
        null,
        null,
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
    )?.use {
        cursor ->

        while (cursor.moveToNext()){
            val name = cursor.getString(
                cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            )

            val phone = cursor.getString(cursor.getColumnIndex(
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ))

            contacts.add(
                Contact(name = name,
                    phoneNumber = phone,
                    email = null
                )
            )

        }
    }


    return contacts
}