package in.Welove.Model;

public class ChatList {

    private String id;
    private String lastMessage;
    private Long  timestamp1;

    public ChatList() {
    }

    public ChatList(String id, String lastMessage, Long timestamp1) {
        this.id = id;
        this.lastMessage = lastMessage;
        this.timestamp1 = timestamp1;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getLastMessage() {
        return lastMessage;
    }

    public void setLastMessage(String lastMessage) {
        this.lastMessage = lastMessage;
    }

    public Long getTimestamp1() {
        return timestamp1;
    }

    public void setTimestamp1(Long timestamp1) {
        this.timestamp1 = timestamp1;
    }
}
