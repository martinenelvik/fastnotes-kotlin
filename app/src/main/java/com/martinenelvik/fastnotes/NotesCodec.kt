package com.martinenelvik.fastnotes

// En enkel "codec" (tittel og innhold separert) – nok for assignment 1
// Format: id|title|content, én note per linje. Vi "escaper" \n og |.
object NotesCodec {
    private fun esc(s: String) = s.replace("\\", "\\\\").replace("\n", "\\n").replace("|", "\\p")
    private fun unesc(s: String) = s.replace("\\p", "|").replace("\\n", "\n").replace("\\\\", "\\")

    fun encode(notes: List<Note>): String =
        notes.joinToString("\n") { n ->
            "${n.id}|${esc(n.title)}|${esc(n.content)}"
        }

    fun decode(raw: String): List<Note> {
        if (raw.isBlank()) return emptyList()
        return raw.lines()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split("|", limit = 3)
                if (parts.size != 3) return@mapNotNull null
                val id = parts[0].toIntOrNull() ?: return@mapNotNull null
                Note(
                    id = id,
                    title = unesc(parts[1]),
                    content = unesc(parts[2])
                )
            }
    }
}
