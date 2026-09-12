/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

/**
 *
 * @author victor-hugo
 */


package com.mycompany.digital_acess_project;
import java.awt.MouseInfo;
import java.awt.Point;

public class Monitora_Mouse {
    public static void main(String args[]){
        while(true){
            Point posicao = MouseInfo.getPointerInfo().getLocation();
            System.out.println("X: " + posicao.x +
                    "| Y: " + posicao.y);
        }
    }
}
