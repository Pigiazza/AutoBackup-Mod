package com.autobackup.client;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;
import java.util.function.Consumer;
import java.util.function.IntFunction;

public class DiscreteSliderButton extends AbstractSliderButton {
    private final int steps;
    private final IntFunction<Component> label;
    private final Consumer<Integer> onChange;
    public DiscreteSliderButton(int x,int y,int width,int height,int steps,int initialIndex,
                                IntFunction<Component> label,Consumer<Integer> onChange) {
        super(x,y,width,height,initialIndex/(double)(steps-1));
        this.steps=steps; this.label=label; this.onChange=onChange; updateMessage();
    }
    private int currentIndex(){return (int)Math.round(this.value*(steps-1));}
    @Override protected void updateMessage(){this.setMessage(label.apply(currentIndex()).getString());}
    @Override protected void applyValue(){onChange.accept(currentIndex());}
}
