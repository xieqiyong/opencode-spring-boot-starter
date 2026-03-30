package com.xie.opencode.core.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.ArrayList;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class SendMessageRequest {

    private ModelRef model;

    private String agent;

    private Boolean noReply;

    private String system;

    private String variant;

    private List<MessagePart> parts = new ArrayList<MessagePart>();

    public static SendMessageRequest text(String prompt) {
        SendMessageRequest request = new SendMessageRequest();
        request.getParts().add(new MessagePart("text", prompt));
        return request;
    }

    public ModelRef getModel() {
        return this.model;
    }

    public void setModel(ModelRef model) {
        this.model = model;
    }

    public String getAgent() {
        return this.agent;
    }

    public void setAgent(String agent) {
        this.agent = agent;
    }

    public Boolean getNoReply() {
        return this.noReply;
    }

    public void setNoReply(Boolean noReply) {
        this.noReply = noReply;
    }

    public String getSystem() {
        return this.system;
    }

    public void setSystem(String system) {
        this.system = system;
    }

    public String getVariant() {
        return this.variant;
    }

    public void setVariant(String variant) {
        this.variant = variant;
    }

    public List<MessagePart> getParts() {
        return this.parts;
    }

    public void setParts(List<MessagePart> parts) {
        this.parts = parts;
    }
}
