package com.ticketdesk.ai;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ticketdesk.ai.dto.ClassificationResponse;
import com.ticketdesk.ai.dto.SummaryResponse;
import com.ticketdesk.ai.dto.SuggestReplyResponse;
import com.ticketdesk.common.CurrentUser;

@RestController
@RequestMapping("/api/tickets/{id}/ai")
public class AiController {

    private final CurrentUser currentUser;
    private final AiService ai;

    public AiController(CurrentUser currentUser, AiService ai) {
        this.currentUser = currentUser;
        this.ai = ai;
    }

    @PostMapping("/classify")
    public ClassificationResponse classify(@PathVariable Long id) {
        return ai.classify(id, currentUser.get());
    }

    @PostMapping("/summary")
    public SummaryResponse summary(@PathVariable Long id) {
        return ai.summary(id, currentUser.get());
    }

    @PostMapping("/suggest-reply")
    public SuggestReplyResponse suggestReply(@PathVariable Long id) {
        return ai.suggestReply(id, currentUser.get());
    }
}
