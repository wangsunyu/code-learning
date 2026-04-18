package com.example.voiceassistant.context;

import com.example.voiceassistant.facade.VoiceFacade;
import com.example.voiceassistant.state.*;

/**
 * 语音上下文（状态模式）。
 * 持有当前状态，对外暴露事件触发方法。
 * 对应 aiuiassistant2.0 中的 SpeechStateMachine。
 */
public class SpeechContext {
    private SpeechState currentState;
    private VoiceFacade voiceFacade;

    public SpeechContext() {
        this.currentState = new IdleState();
    }

    public void setVoiceFacade(VoiceFacade facade) {
        this.voiceFacade = facade;
    }

    public VoiceFacade getVoiceFacade() {
        return voiceFacade;
    }

    public void setState(SpeechState state) {
        System.out.println("[状态切换] " + currentState.getStateName() + " → " + state.getStateName());
        this.currentState = state;
    }

    public void start() {
        currentState.onStart(this);
    }

    public void stop(String text) {
        currentState.onStop(this, text);
    }

    public void complete(String result) {
        currentState.onComplete(this, result);
    }

    public void error(String msg) {
        currentState.onError(this, msg);
    }

    public String getCurrentStateName() {
        return currentState.getStateName();
    }
}
