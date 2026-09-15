import { useState } from 'react'
import './App.css'
import ListTrackDaysComponent from './components/ListTrackDaysComponent'
import HomePageComponent from './components/HomePage'
import TestComponent from './components/Test'

function App() {

  return (
    <>
      <HomePageComponent/>
      <ListTrackDaysComponent/>
    </>
  )
}

export default App
