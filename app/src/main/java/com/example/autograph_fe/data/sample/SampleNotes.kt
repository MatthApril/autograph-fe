package com.example.autograph_fe.data.sample

import com.example.autograph_fe.data.model.Folder
import com.example.autograph_fe.data.model.FolderColors
import com.example.autograph_fe.data.model.FolderIcons
import com.example.autograph_fe.data.model.Note
import com.example.autograph_fe.data.model.NoteContentCodec

/** Fixed example notes for previews, the fake repository and the debug editor start. */
object SampleNotes {

    // Fixed times (epoch ms) so previews and tests don't change between runs
    private const val DAY = 24L * 60 * 60 * 1000
    private const val BASE = 1_796_601_600_000L   // 2026-12-07 00:00 UTC

    val lecture: Note = sample(
        id = "sample-lecture",
        title = "Basis Data · Normalisasi",
        json = """
            {"v":1,"blocks":[
             {"id":"b1","type":"heading","level":1,"text":"Normalisasi"},
             {"id":"b2","type":"paragraph","text":"Tujuannya: mengurangi duplikasi dan anomali saat update.","spans":[{"start":11,"end":31,"style":"bold"}]},
             {"id":"b3","type":"bullet","text":"1NF: nilai atomik"},
             {"id":"b4","type":"bullet","text":"2NF: tanpa ketergantungan parsial"},
             {"id":"b5","type":"bullet","indent":1,"text":"berlaku untuk kunci gabungan","spans":[{"start":0,"end":28,"style":"italic"}]},
             {"id":"b6","type":"quote","text":"Satu fakta, satu tempat."},
             {"id":"b7","type":"paragraph","text":"3NF: tidak ada ketergantungan transitif"}
            ]}
        """,
        createdAt = BASE - 6 * DAY,
        updatedAt = BASE - 1 * DAY,
    )

    val shopping: Note = sample(
        id = "sample-shopping",
        title = "Belanja minggu ini",
        json = """
            {"v":1,"blocks":[
             {"id":"c1","type":"checklist","checked":true,"text":"Susu"},
             {"id":"c2","type":"checklist","checked":true,"text":"Roti"},
             {"id":"c3","type":"checklist","checked":false,"text":"Telur"},
             {"id":"c4","type":"checklist","checked":false,"text":"Kopi (merek biasa)","spans":[{"start":5,"end":18,"style":"italic"}]},
             {"id":"c5","type":"divider"},
             {"id":"c6","type":"paragraph","text":"Budget: Rp200.000","spans":[{"start":8,"end":17,"style":"bold"},{"start":8,"end":17,"style":"color","value":"red"}]}
            ]}
        """,
        createdAt = BASE - 3 * DAY,
        updatedAt = BASE - 2 * DAY,
        isFavorite = true,
    )

    val journal: Note = sample(
        id = "sample-journal",
        title = "Jalan pagi",
        json = """
            {"v":1,"blocks":[
             {"id":"d1","type":"paragraph","text":"Cahayanya lembut hari ini.","spans":[{"start":10,"end":16,"style":"italic"}]},
             {"id":"d2","type":"drawing_space","height":0.45},
             {"id":"d3","type":"paragraph","text":"Ingat ide taman atap.","spans":[{"start":10,"end":20,"style":"color","value":"indigo"}]}
            ]}
        """,
        createdAt = BASE - 4 * DAY,
        updatedAt = BASE - 4 * DAY,
        pinnedAt = BASE - 4 * DAY,
    )

    val meeting: Note = sample(
        id = "sample-meeting",
        title = "Rapat sprint 3",
        json = """
            {"v":1,"blocks":[
             {"id":"e1","type":"heading","level":2,"text":"Pembagian tugas"},
             {"id":"e2","type":"table","header":true,"rows":[["Tugas","PIC","Deadline"],["Home","Han","10 Des"],["Editor","Matt","14 Des"]]},
             {"id":"e3","type":"image","path":"images/sample.jpg","url":null,"width":1280,"height":720,"caption":"Foto papan sprint"},
             {"id":"e4","type":"paragraph","text":"Demo hari Jumat, jangan lupa rekam video","spans":[{"start":17,"end":40,"style":"bold"},{"start":17,"end":40,"style":"color","value":"red"}]}
            ]}
        """,
        createdAt = BASE - 2 * DAY,
        updatedAt = BASE,
    )

    val all: List<Note> = listOf(lecture, shopping, journal, meeting)

    private fun sample(
        id: String,
        title: String,
        json: String,
        createdAt: Long,
        updatedAt: Long,
        isFavorite: Boolean = false,
        pinnedAt: Long? = null,
    ): Note {
        val content = NoteContentCodec.parse(json)
        return Note(
            id = id,
            folderId = null,
            title = title,
            content = content,
            plainText = NoteContentCodec.toPlainText(content),
            hasInk = false,
            hasImage = NoteContentCodec.hasImage(content),
            isFavorite = isFavorite,
            pinnedAt = pinnedAt,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }
}

object SampleFolders {
    val all: List<Folder> = listOf(
        Folder(id = "folder-work", name = "Work & ideas", color = FolderColors.INDIGO, icon = FolderIcons.FOLDER, sortOrder = 0, noteCount = 0),
        Folder(id = "folder-personal", name = "Personal", color = FolderColors.AMBER, icon = FolderIcons.HEART, sortOrder = 1, noteCount = 0),
        Folder(id = "folder-reading", name = "Reading notes", color = FolderColors.GREEN, icon = FolderIcons.BOOK, sortOrder = 2, noteCount = 0),
        Folder(id = "folder-archive", name = "Archive", color = FolderColors.GRAY, icon = FolderIcons.FOLDER, sortOrder = 3, noteCount = 0),
    )
}
