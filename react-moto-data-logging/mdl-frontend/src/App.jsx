import { useState } from 'react'
import './App.css'
import ListTrackDaysComponent from './components/ListTrackDaysComponent'
import HomePageComponent from './components/HomePage'
import TestComponent from './components/Test'
import Test from './components/Test'
import ListSessionsComponent from './components/ListSessionsComponent'
import ListLapsComponent from './components/ListLapsComponent'

function App() {

  return (
    <>
      <HomePageComponent/>
      <Test/>
    </>
  )
}

export default App

