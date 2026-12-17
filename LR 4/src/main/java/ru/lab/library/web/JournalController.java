package ru.lab.library.web;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class JournalController {
    private final JdbcTemplate jdbc;

    public JournalController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/changes")
    String journal(Model model) {
        model.addAttribute("changes", jdbc.queryForList("""
                SELECT to_char(changed_at AT TIME ZONE 'UTC', 'DD.MM.YYYY HH24:MI:SS') AS moment,
                       operation, entity_type, entity_id, details::text AS snapshot
                FROM change_log ORDER BY changed_at DESC LIMIT 100
                """));
        return "changes";
    }
}
