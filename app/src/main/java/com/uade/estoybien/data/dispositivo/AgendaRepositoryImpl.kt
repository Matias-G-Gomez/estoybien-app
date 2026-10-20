package com.uade.estoybien.data.dispositivo

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import android.util.Log
import com.uade.estoybien.domain.model.ContactoAgenda
import com.uade.estoybien.domain.repository.AgendaRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lee el contacto elegido con el selector de teléfonos del sistema. El selector otorga permiso
 * de lectura temporal sobre ese contacto, así que no hace falta READ_CONTACTS.
 */
@Singleton
class AgendaRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : AgendaRepository {

    override suspend fun leerContacto(uri: String): ContactoAgenda? = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.query(
                Uri.parse(uri),
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                ),
                null,
                null,
                null,
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                ContactoAgenda(
                    nombre = cursor.getString(0).orEmpty(),
                    telefono = cursor.getString(1).orEmpty(),
                )
            }
        } catch (e: SecurityException) {
            Log.w("AgendaRepository", "Sin acceso al contacto elegido", e)
            null
        }
    }
}
