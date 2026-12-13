package common.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * One row of the connected-clients table on the Server Monitor (class diagram, common.entity).
 * {@code clientId} was added to the model by ADR-0008: a reconnecting client reuses its DISCONNECTED
 * row with the same IP and gets the new clientId.
 * Mutable on purpose: ServerMonitorController updates the row in place.
 */
public class ConnectedClientInfo implements Serializable {
    private static final long serialVersionUID = 1L;

    private String clientId;
    private final String ipAddress;
    private String hostName;
    private ConnectionStatus status;
    private LocalDateTime lastChange;

    public ConnectedClientInfo(String clientId, String ipAddress) {
        this.clientId = clientId;
        this.ipAddress = ipAddress;
        this.hostName = ipAddress;            // replaced when the reverse-DNS lookup returns (ADR-0002)
        this.status = ConnectionStatus.CONNECTED;
        this.lastChange = LocalDateTime.now();
    }

    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }
    public String getIpAddress() { return ipAddress; }
    public String getHostName() { return hostName; }
    public void setHostName(String hostName) { this.hostName = hostName; }
    public ConnectionStatus getStatus() { return status; }
    public void setStatus(ConnectionStatus status) { this.status = status; }
    public LocalDateTime getLastChange() { return lastChange; }
    public void setLastChange(LocalDateTime lastChange) { this.lastChange = lastChange; }

    /** Copy used to hand a snapshot to the UI thread, so the screen never shares a mutable row with the server. */
    public ConnectedClientInfo copy() {
        ConnectedClientInfo c = new ConnectedClientInfo(clientId, ipAddress);
        c.hostName = hostName;
        c.status = status;
        c.lastChange = lastChange;
        return c;
    }
}
