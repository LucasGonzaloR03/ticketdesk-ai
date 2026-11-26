package com.ticketdesk.ai;

import com.ticketdesk.ticket.Category;
import com.ticketdesk.ticket.Priority;

public record AiClassification(Category categoria, Priority prioridad, String motivo) {
}
