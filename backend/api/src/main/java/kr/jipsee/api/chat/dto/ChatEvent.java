package kr.jipsee.api.chat.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import kr.jipsee.global.exception.ErrorCode;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
@JsonSubTypes({
    @JsonSubTypes.Type(value = ChatEvent.Delta.class, name = "delta"),
    @JsonSubTypes.Type(value = ChatEvent.Done.class, name = "done"),
    @JsonSubTypes.Type(value = ChatEvent.Error.class, name = "error")
})
public sealed interface ChatEvent {

    record Delta(String text) implements ChatEvent {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record Done(ChatMessageResponse message, Long chatId, String title) implements ChatEvent {}

    record Error(String code) implements ChatEvent {

        public static Error internal() {
            return new Error(ErrorCode.INTERNAL_ERROR.name());
        }
    }

    record Heartbeat() implements ChatEvent {}
}
