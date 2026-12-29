package com.sentongoharuna.pulse

import android.content.Context
import com.wireguard.config.Config
import com.wireguard.crypto.KeyPair
import org.json.JSONObject

/** A fresh phone key per connection. Only its public half goes into the signed DU request. */
internal object DuGateway {
    fun connect(c:Context):Config {
        Cloud84.init(c)
        check(Cloud84.me.isNotEmpty() && !Cloud84.privateHost(c))
        val client=KeyPair()
        val response=Cloud84.chat86(JSONObject().put("action","vpnEnroll")
            .put("key",client.publicKey.toBase64()))
        return config(client,response)
    }

    fun config(client:KeyPair,response:JSONObject):Config {
        val endpoint=response.getString("ipv4")
        val parts=endpoint.split('.').map{part->
            part.toInt().also{require(it in 0..255 && it.toString()==part)}
        }
        require(parts.size==4 && parts[0] in 1..223 && parts[0] !in listOf(10,127))
        require(!(parts[0]==169 && parts[1]==254 || parts[0]==172 && parts[1] in 16..31 ||
            parts[0]==192 && parts[1]==168 || parts[0]==100 && parts[1] in 64..127))
        val slot=response.getInt("slot")
        require(slot in 2..254)
        val peer=response.getString("server")
        require(Regex("[A-Za-z0-9+/]{43}=").matches(peer))
        val raw="""[Interface]
PrivateKey = ${client.privateKey.toBase64()}
Address = 10.84.19.$slot/32
DNS = 1.1.1.1, 1.0.0.1
MTU = 1280

[Peer]
PublicKey = $peer
Endpoint = $endpoint:51820
AllowedIPs = 0.0.0.0/0, ::/0
PersistentKeepalive = 25
""".toByteArray()
        return try{Profile107.parse(raw)}finally{raw.fill(0)}
    }
}
