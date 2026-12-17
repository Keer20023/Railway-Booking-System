package com.railway.booking.dto;

public class ChatResponse {

    private String reply;
    private String mode;
    private ChatAction action;

    public ChatResponse() {
    }

    public ChatResponse(String reply, String mode, ChatAction action) {
        this.reply = reply;
        this.mode = mode;
        this.action = action;
    }

    public String getReply() {
        return reply;
    }

    public void setReply(String reply) {
        this.reply = reply;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public ChatAction getAction() {
        return action;
    }

    public void setAction(ChatAction action) {
        this.action = action;
    }
}
