package com.gmail.bobason01.questmanager.addon;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;

/**
 * QuestAddon
 *
 * 모든 QuestManager 애드온은 이 인터페이스를 구현해야 한다.
 * onEnable(QuestManagerPlugin core) 에서 코어 API 에 접근 가능하다.
 *
 * 구현체는 /plugins/QuestManager/addon/*.jar 에 넣으면
 * 코어가 자동으로 로드하고 onEnable()을 호출한다.
 *
 * 성능 중심 설계: 리플렉션 최소화 / 코어와 직접 참조
 */
public interface QuestAddon {

    /**
     * 애드온이 로드될 때 호출된다.
     * 코어 플러그인 인스턴스가 주어지므로 QuestManager API 접근 가능.
     *
     * @param core QuestManagerPlugin instance
     */
    void onEnable(QuestManagerPlugin core);

    /**
     * 서버가 종료되거나 애드온이 비활성화될 때 호출된다.
     * 파일 저장이나 리소스 해제를 여기서 처리한다.
     */
    void onDisable();

    /**
     * 애드온 이름 (로그 및 디버깅용)
     */
    String getName();
}
