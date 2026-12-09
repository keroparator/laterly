package com.keroparator.laterly.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ItemType { TEXT, VIDEO, AUDIO, OTHER, NOTE }

/** Önizleme (başlık/görsel) çekme durumu. */
enum class PreviewState { PENDING, DONE, FAILED }

@Entity(
    tableName = "items",
    indices = [Index(value = ["url"], unique = true)],
)
data class Item(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Bağlantı; düz metin paylaşımında null. */
    val url: String?,
    /** Bağlantısız paylaşılan düz metin ya da bağlantıyla gelen ek metin. */
    val text: String?,
    val title: String?,
    val siteName: String?,
    val imageUrl: String?,
    val type: ItemType,
    val createdAt: Long,
    /** Kullanıcı okundu işaretlediği an; null = sırada. */
    val readAt: Long?,
    val previewState: PreviewState,
) {
    val isRead: Boolean get() = readAt != null
}
