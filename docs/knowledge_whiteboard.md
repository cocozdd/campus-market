# Obsidian 鐧芥澘锛堢煡璇嗘€昏锛?
> 杩欎釜鐧芥澘鐢?Mermaid 鍥炬妸涓昏鏂囨。鍜屽畠浠殑鍏崇郴杩炴帴璧锋潵銆傚鍒跺埌 Obsidian 涓嵆鍙洿鎺ラ瑙堟垨缁х画鎵╁睍銆?
> 灏?`资料总结` 鏇挎崲鎴愪綘鐨?Obsidian Vault 鍚嶇О锛孧ermaid 鑺傜偣鍗冲彲鐐瑰嚮璺宠浆銆?
```mermaid
graph LR
    subgraph Backend & Infra
        JB[[Java Backend]]
        MYSQL[[MySQL Notes]]
        REDIS[[Redis Notes]]
        RLOGIN[[Redis Login]]
        KAFKA[[Kafka Reference]]
        FLASH[[Flash Sale]]
    end

    subgraph DevOps
        COMPOSE[[Compose Walkthrough]]
        TROUBLE[[Deployment Troubleshooting]]
        DK8S[[Docker & K8s Plan]]
        CI[[CI/CD Notes]]
        AI[[AI Assisted Dev]]
    end

    subgraph CV & DL Notes
        ATTN[[Attention U-Net]]
        SWIN[[Swin-Unet]]
        VMAMBA[[VMamba & VSS]]
        DLCORE[[DL Core Notes]]
    end

    JB --> MYSQL
    JB --> REDIS
    JB --> KAFKA
    JB --> FLASH
    REDIS --> RLOGIN
    FLASH --> MYSQL
    FLASH --> REDIS

    COMPOSE --> TROUBLE
    COMPOSE --> DK8S
    COMPOSE --> CI
    CI --> AI

    ATTN --> SWIN
    SWIN --> VMAMBA
    DLCORE --> ATTN
    DLCORE --> SWIN
    DLCORE --> VMAMBA

    JB -.-> COMPOSE
    JB -.-> CI
    KAFKA -.-> COMPOSE
    REDIS -.-> TROUBLE

    click JB "obsidian://open?vault=%E8%B5%84%E6%96%99%E6%80%BB%E7%BB%93&file=docs/java_backend_notes.md"
    click MYSQL "obsidian://open?vault=%E8%B5%84%E6%96%99%E6%80%BB%E7%BB%93&file=docs/mysql_notes.md"
    click REDIS "obsidian://open?vault=%E8%B5%84%E6%96%99%E6%80%BB%E7%BB%93&file=docs/redis_full_notes.md"
    click RLOGIN "obsidian://open?vault=%E8%B5%84%E6%96%99%E6%80%BB%E7%BB%93&file=docs/redis_login_session.md"
    click KAFKA "obsidian://open?vault=%E8%B5%84%E6%96%99%E6%80%BB%E7%BB%93&file=docs/kafka_event_reference.md"
    click FLASH "obsidian://open?vault=%E8%B5%84%E6%96%99%E6%80%BB%E7%BB%93&file=docs/flash_sale_feature.md"
    click COMPOSE "obsidian://open?vault=%E8%B5%84%E6%96%99%E6%80%BB%E7%BB%93&file=docs/docker_compose_deploy_walkthrough.md"
    click TROUBLE "obsidian://open?vault=%E8%B5%84%E6%96%99%E6%80%BB%E7%BB%93&file=docs/deployment_troubleshooting.md"
    click DK8S "obsidian://open?vault=%E8%B5%84%E6%96%99%E6%80%BB%E7%BB%93&file=docs/docker_k8s_plan.md"
    click CI "obsidian://open?vault=%E8%B5%84%E6%96%99%E6%80%BB%E7%BB%93&file=docs/interview_ci_cd_notes.md"
    click AI "obsidian://open?vault=%E8%B5%84%E6%96%99%E6%80%BB%E7%BB%93&file=docs/ai_assisted_dev.md"
    click ATTN "obsidian://open?vault=%E8%B5%84%E6%96%99%E6%80%BB%E7%BB%93&file=docs/attention_unet_notes.md"
    click SWIN "obsidian://open?vault=%E8%B5%84%E6%96%99%E6%80%BB%E7%BB%93&file=docs/swin_unet_notes.md"
    click VMAMBA "obsidian://open?vault=%E8%B5%84%E6%96%99%E6%80%BB%E7%BB%93&file=docs/vmamba_vss_notes.md"
    click DLCORE "obsidian://open?vault=%E8%B5%84%E6%96%99%E6%80%BB%E7%BB%93&file=docs/deep_learning_core_notes.md"
```

## 浣跨敤寤鸿
- 鍦?Obsidian 涓柊寤?Canvas 鎴?Markdown锛岀矘璐翠笂杩板唴瀹瑰嵆鍙敓鎴愬浘璋便€?- 濡傞渶杩涗竴姝ユ媶鍒嗭紝鍙妸闆嗙兢灞曞紑鎴愬崟鐙殑鐧芥澘锛屽苟鍦ㄦ瘡涓妭鐐规梺琛ュ厖 TODO/寮曠敤銆?- 涔熷彲浠ュ湪 Canvas 閲屽紩鍏?`docs/` 鐩綍涓嬬殑鍘熷鏂囦欢锛岃鐧芥澘鎴愪负鐭ヨ瘑瀵艰埅銆?



